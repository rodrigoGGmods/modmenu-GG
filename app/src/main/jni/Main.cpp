#include <cstdio>
#include <cstring>
#include <iterator>
#include <string>
#include <thread>
#include <jni.h>
#include <unistd.h>
#include "Includes/Logger.h"
#include "Includes/obfuscate.h"
#include "Includes/Utils.hpp"
#include "Menu/Menu.hpp"
#include "Menu/Jni.hpp"
#include "Includes/Macros.h"
#include "dobby.h"
#include "Games/StrikeOpsAimbot.hpp"

//Target main lib here
#define targetLibName OBFUSCATE("libil2cpp.so")

// ---------------------------------------------------------------- menu

// O número antes do "_" é o mesmo do "case" em Changes().
// Para ver todos os tipos de botão, veja Docs/Usage.md e o Main.cpp da branch main.
jobjectArray GetFeatureList(JNIEnv *env, jobject context) {
    const char *features[] = {
            OBFUSCATE("Category_Aimbot (offline, contra bots)"),
            OBFUSCATE("1_Toggle_Ligar aimbot"),
            OBFUSCATE("2_Toggle_True_Só quando atirar"),
            OBFUSCATE("3_SeekBar_Suavidade_1_10"),
            OBFUSCATE("4_SeekBar_Alcance_1_5"),
            OBFUSCATE("5_SeekBar_Subir a mira (cm)_0_80"),
            OBFUSCATE("6_Button_Testar aimbot"),
            OBFUSCATE("RichTextView_Deixe a <b>mira automática</b> do jogo ligada. Feito para a versão 2.0.16."),
            OBFUSCATE("ButtonLink_Canal Rodrigo GG_https://youtube.com/@rodrigogg3019"),
    };

    int total = std::size(features);
    auto ret = (jobjectArray) env->NewObjectArray(total, env->FindClass(OBFUSCATE("java/lang/String")),
                                                  env->NewStringUTF(""));
    for (int i = 0; i < total; i++)
        env->SetObjectArrayElement(ret, i, env->NewStringUTF(features[i]));
    return ret;
}

std::string textoDoEstado() {
    using namespace StrikeOps;
    char numeros[128];
    snprintf(numeros, sizeof(numeros), "distância %.1f, falta girar %.1f / %.1f",
             distancia.load(), faltaX.load(), faltaY.load());
    switch (estado.load()) {
        case SEM_HOOK: return "Hook não rodou: entre numa partida. Se continuar, a versão do jogo não é a 2.0.16 ou o aparelho é 32 bits";
        case ESPERANDO: return "Hook funcionando! Ligue o aimbot";
        case CLASSE_ERRADA: return "Endereço errado: esta não é a versão 2.0.16 do jogo";
        case SEM_CAMERA: return "Não achei a câmera do jogador";
        case SEM_INIMIGO: return "Nenhum inimigo escolhido: ligue a mira automática do jogo e olhe para um inimigo";
        case SEM_POSICAO: return "A posição do inimigo veio estranha";
        case PRONTO: return std::string("Inimigo achado! Atire para mirar: ") + numeros;
        case MIRANDO: return std::string("Mirando: ") + numeros;
        default: return "?";
    }
}

void Changes(JNIEnv *env, jclass clazz, jobject obj, jint featNum, jstring featName, jint value, jlong Lvalue, jboolean boolean, jstring text) {
    switch (featNum) {
        case 1: StrikeOps::ligado = boolean; break;
        case 2: StrikeOps::soAtirando = boolean; break;
        case 3: StrikeOps::suavidade = value; break;
        case 4: StrikeOps::alcance = value < 1 ? 1 : value; break;
        case 5: StrikeOps::alturaCm = value; break;
        case 6: Toast(env, obj, textoDoEstado().c_str(), ToastLength::LENGTH_LONG); break;
        default: break;
    }
}

// ---------------------------------------------------------------- funções do Unity

// A própria libil2cpp.so exporta estas funções. São procuradas pelo nome, sem RVA.
void *(*object_get_class)(void *objeto);
const char *(*class_get_name)(void *classe);
const void *(*class_get_method)(void *classe, const char *nome, int parametros);

bool ehDaClasse(void *objeto, const char *nome) {
    const char *classe = class_get_name(object_get_class(objeto));
    return classe && strcmp(classe, nome) == 0;
}

// Transform.position
bool posicaoDe(void *transform, StrikeOps::Vector3 &saida) {
    static const void *metodo = class_get_method(object_get_class(transform), "get_position", 0);
    if (metodo == nullptr) return false;
    // O primeiro campo de MethodInfo é o endereço do código
    auto funcao = *(StrikeOps::Vector3 (**)(void *, const void *)) metodo;
    if (funcao == nullptr) return false;
    saida = funcao(transform, metodo);
    return true;
}

// ---------------------------------------------------------------- hook

void (*old_CrossHairUpdate)(void *instance, const void *method);
void CrossHairUpdate(void *instance, const void *method) {
    StrikeOps::quadro(instance, [&] { old_CrossHairUpdate(instance, method); });
}

// we will run our hacks in a new thread so our while loop doesn't block process main thread
void hack_thread() {
    // libil2cpp.so is not loaded into memory immediately
    while (!isLibraryLoaded(targetLibName)) {
        sleep(1);
    }

#if defined(__aarch64__)
    object_get_class = (void *(*)(void *)) getAbsoluteAddress(targetLibName, OBFUSCATE("il2cpp_object_get_class"));
    class_get_name = (const char *(*)(void *)) getAbsoluteAddress(targetLibName, OBFUSCATE("il2cpp_class_get_name"));
    class_get_method = (const void *(*)(void *, const char *, int)) getAbsoluteAddress(targetLibName, OBFUSCATE("il2cpp_class_get_method_from_name"));
    if (!object_get_class || !class_get_name || !class_get_method) {
        LOGE(OBFUSCATE("il2cpp functions not found"));
        return;
    }
    StrikeOps::ehDaClasse = ehDaClasse;
    StrikeOps::posicaoDe = posicaoDe;
    HOOK(targetLibName, STRIKE_UICROSSHAIR_UPDATE, CrossHairUpdate, old_CrossHairUpdate);
#endif

    LOGI(OBFUSCATE("Done"));
}

// Executed immediately when System.loadLibrary("lib_name") is called
__attribute__((constructor))
void lib_main() {
    // Create a new thread so it does not block the main thread, means the game would not freeze
    std::thread(hack_thread).detach();
}
