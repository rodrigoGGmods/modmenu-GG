#include "Includes/obfuscate.h"
#include "Menu/Menu.hpp"

void Init(JNIEnv *env, jobject thiz, jobject ctx, jobject title, jobject subtitle) {
    //Set title
    setText(env, title, OBFUSCATE("<b>ModMenu GG</b>"));

    //Set sub title
    //Please keep the credits of the original project
    setText(env, subtitle, OBFUSCATE("<b><font color='#66E08A'>Modded by (your name)</font> | "
                                     "ModMenu GG by rodrigoGGmods | "
                                     "Based on LGL Mod Menu: https://github.com/LGLTeam/Android-Mod-Menu</b>"));

    //Dialog Example
    Dialog(env,
           ctx,
           OBFUSCATE("ModMenu GG"),
           OBFUSCATE("Free and open source (GPL-3.0).\nBased on LGL Mod Menu by LGLTeam."),
           OBFUSCATE("GitHub"), // set nullptr if btn-link is not needed
           OBFUSCATE("OK"),
           5, // set 0 if auto-close is not needed
           OBFUSCATE("https://github.com/rodrigoGGmods/modmenu-GG")); // set nullptr if btn-link is not needed

    //Toast Example
    //Toast(env, ctx, OBFUSCATE("Modded by YOU"), ToastLength::LENGTH_LONG);
}

jstring Icon(JNIEnv *env, jobject thiz) {
    //Use https://www.base64encode.org/ to encode your image to base64
    return env->NewStringUTF(
            OBFUSCATE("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"));
}

jstring IconWebViewData(JNIEnv *env, jobject thiz) {

    //WebView support GIF animation. Upload your image or GIF on imgur.com or other sites

    // From internet (Requires android.permission.INTERNET)
    // return env->NewStringUTF(OBFUSCATE("https://i.imgur.com/SujJ85j.gif"));

    // Base64 html:
    // return env->NewStringUTF("data:image/png;base64, <encoded base64 here>");

    // To disable it, return nullptr. It will use normal image above:
    // return nullptr

    //return env->NewStringUTF(OBFUSCATE_KEY("https://i.imgur.com/SujJ85j.gif", 'u'));
    return nullptr;
}

jobjectArray SettingsList(JNIEnv *env, jobject activityObject) {
    jobjectArray ret;

    const char *features[] = {
            //The numbers are handled in Menu.java, and the texts are translated in Lang.java
            OBFUSCATE("Category_Settings"),
            OBFUSCATE("-1_Toggle_Save feature preferences"), //-1 is checked on Preferences.java
            OBFUSCATE("-3_Toggle_Auto size vertically"),
            OBFUSCATE("Category_Appearance"),
            OBFUSCATE("-4_Spinner_Theme_Cyan,Green,Purple,Red,Gold"),
            OBFUSCATE("-5_SeekBar_Icon opacity_10_100"),
            OBFUSCATE("Category_Menu"),
            OBFUSCATE("-7_Button_Reset all features"),
            OBFUSCATE("-6_Button_Close settings"),
            OBFUSCATE("Category_Credits"),
            OBFUSCATE("ButtonLink_Original project (LGLTeam)_https://github.com/LGLTeam/Android-Mod-Menu"),
            OBFUSCATE("ButtonLink_ModMenu GG source code_https://github.com/rodrigoGGmods/modmenu-GG"),
    };

    int Total_Feature = (sizeof features /
                         sizeof features[0]); //Now you dont have to manually update the number everytime;
    ret = (jobjectArray)
            env->NewObjectArray(Total_Feature, env->FindClass(OBFUSCATE("java/lang/String")),
                                env->NewStringUTF(""));
    int i;
    for (i = 0; i < Total_Feature; i++)
        env->SetObjectArrayElement(ret, i, env->NewStringUTF(features[i]));

    return (ret);
}
