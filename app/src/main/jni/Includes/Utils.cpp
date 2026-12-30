#include "obfuscate.h"
#include "Utils.hpp"
#include <atomic>
#include <mutex>
#include <sstream>

//Used by both the UI thread and hack_thread
static std::map<std::string, uintptr_t> lib_links;
static std::mutex lib_links_mutex;
static std::atomic<bool> mainLibLoaded(false);

/// base address of the library, or 0 if it is not loaded yet
uintptr_t getLibraryAddress(const char *libraryName) {
    std::lock_guard<std::mutex> lock(lib_links_mutex);
    auto it = lib_links.find(libraryName);
    if (it != lib_links.end()) return it->second;

    void *handle = xdl_open(libraryName, XDL_DEFAULT);
    if (handle == nullptr) return 0;

    xdl_info_t info{};
    int res = xdl_info(handle, XDL_DI_DLINFO, &info);
    xdl_close(handle);
    if (res < 0) {
        LOGE(OBFUSCATE("xdl_info failed for %s"), libraryName);
        return 0;
    }
    return lib_links[libraryName] = (uintptr_t) info.dli_fbase;
}

/// address of the symbol, or nullptr if it was not found
void* getSymAddress(const char *libraryName, const char *SymName) {
    void *handle = xdl_open(libraryName, XDL_DEFAULT);
    if (handle == nullptr) {
        LOGE(OBFUSCATE("xdl_open failed for %s"), libraryName);
        return nullptr;
    }

    void *symbol_addr = xdl_sym(handle, SymName, nullptr); // lookup "dynamic link symbols" in .dynsym
    if (symbol_addr == nullptr)
        symbol_addr = xdl_dsym(handle, SymName, nullptr); // lookup "debugging symbols" in .symtab and ".symtab in .gnu_debugdata

    xdl_close(handle);
    if (symbol_addr == nullptr) LOGE(OBFUSCATE("Symbol %s not found in %s"), SymName, libraryName);
    return symbol_addr;
}

void* getAbsAddress(const char *libraryName, uintptr_t relativeAddr) {
    uintptr_t base = getLibraryAddress(libraryName);
    if (base == 0) {
        LOGE(OBFUSCATE("%s is not loaded"), libraryName);
        return nullptr;
    }
    return (void*)(base + relativeAddr);
}

/// returns an empty text if the root was not found
std::string getRelativeAddress(const char *libraryName, const char *rootOffset, const char *addOffset) {
    uintptr_t result = str2offset(rootOffset);
    if (result == 0) {
        auto symbol = (uintptr_t) getSymAddress(libraryName, rootOffset);
        uintptr_t base = getLibraryAddress(libraryName);
        if (symbol == 0 || base == 0) return "";
        result = symbol - base;
    }
    result += str2offset(addOffset);

    std::stringstream ss;
    ss << OBFUSCATE("0x") << std::hex << std::uppercase << result;
    return ss.str();
}

void* getAbsoluteAddress(const char *libraryName, const char *relative) {
    uintptr_t offset = str2offset(relative);

    if(offset != 0) {
        return getAbsAddress(libraryName, offset);
    } else {
        return getSymAddress(libraryName, relative);
        // ElfScanner is still available... you can use it for advanced searches
    }
}

jboolean isGameLibLoaded(JNIEnv *env, jobject thiz) {
    return mainLibLoaded;
}

bool isLibraryLoaded(const char *libraryName) {
    char line[512] = {0};
    FILE *fp = fopen(OBFUSCATE("/proc/self/maps"), OBFUSCATE("rt"));
    if (fp != nullptr) {
        while (fgets(line, sizeof(line), fp)) {
            if (strstr(line, libraryName)) {
                // LOGI(OBFUSCATE("main library (%s) loaded: 0x%llx"), libraryName, getLibraryAddress(libraryName));
                mainLibLoaded = true;
                fclose(fp);
                return true;
            }
        }
        fclose(fp);
    }
    return false;
}

/// "0x1234" or "1234" to a number. Returns 0 if the text is not entirely a hex number,
/// so symbols like "add_score" are not mistaken for the offset 0xADD
uintptr_t str2offset(const char *c) {
    char *end = nullptr;
    uintptr_t offset = strtoull(c, &end, 16);
    return (end != c && *end == '\0') ? offset : 0;
}
