# ModMenu GG

[![Build](https://github.com/rodrigoGGmods/modmenu-GG/actions/workflows/build.yml/badge.svg)](https://github.com/rodrigoGGmods/modmenu-GG/actions/workflows/build.yml)
![License](https://img.shields.io/badge/license-GPL--3.0-blue)

**Versão modificada do [LGL Mod Menu](https://github.com/LGLTeam/Android-Mod-Menu), criado pela LGLTeam. Todo o crédito do projeto original é deles.**

[Português](#português) | [English](#english)

![](Docs/Images/GG/menu.png)

## Português

Modelo de menu flutuante para jogos Android il2cpp e nativos, com KittyMemory, Dobby, xDL e ofuscação de textos. Este projeto é uma base para programadores: os recursos que aparecem no app são exemplos, e você precisa colocar os seus.

### Testar

1. Baixe o APK em [Releases](https://github.com/rodrigoGGmods/modmenu-GG/releases/latest)
2. Instale, abra e permita a sobreposição a outros apps
3. Volte para o app: o menu abre sozinho

O APK mostra só o menu, sem nenhum jogo. Encontrou um problema? Abra uma [issue](https://github.com/rodrigoGGmods/modmenu-GG/issues) com o modelo do aparelho e a versão do Android.

### O que mudou

- Corrigido o fechamento ao abrir com permissão de sobreposição
- Visual novo, com 5 temas e opacidade do ícone
- Menu em português ou inglês, conforme o idioma do aparelho
- Botões `-` e `+` nos controles deslizantes, e opção de restaurar tudo
- O menu lembra a posição e não sai da tela
- Patches e hooks com endereço errado não derrubam mais o jogo
- Suporte a páginas de memória de 16 KB (Android 15+)

Lista completa no [CHANGELOG](CHANGELOG.md).

### Compilar

Precisa de JDK 17 e do Android SDK. A pasta do projeto **não pode ter espaços** no caminho (limitação do NDK).

```
./gradlew assembleRelease
```

Os recursos ficam em `app/src/main/jni/Main.cpp`. Os guias estão na pasta [Docs](Docs) (em inglês).

## English

Floating mod menu template for il2cpp and other native Android games. KittyMemory, Dobby, xDL and string obfuscation included. This is a base for developers: the features in the app are examples, to be replaced with yours.

- **Try it:** install the APK from [Releases](https://github.com/rodrigoGGmods/modmenu-GG/releases/latest), allow drawing over other apps and go back to the app. It only shows the menu, without any game
- **Build it:** JDK 17 and Android SDK, in a path without spaces, then `./gradlew assembleRelease`
- **Use it:** see the [Docs](Docs) folder. Features are in `app/src/main/jni/Main.cpp`
- **What changed:** see the [CHANGELOG](CHANGELOG.md)

Android 5.0 or newer, ARMv7 and ARM64.

## Credits

* **[LGLTeam](https://github.com/LGLTeam/Android-Mod-Menu) - Original project** and its contributors

Credits of the original project:

* Octowolve/Escanor - Mod menu: https://github.com/z3r0Sec/Substrate-Template-With-Mod-Menu
* VanHoevenTR - Mod menu - https://github.com/LGLTeam/VanHoevenTR_Android_Mod_Menu
* MrIkso - First mod menu template https://github.com/MrIkso/FloatingModMenu
* MJx0 A.K.A Ruit - https://github.com/MJx0/KittyMemory
* hexhacking - https://github.com/hexhacking/xDL
* jmpews - https://github.com/jmpews/Dobby
* And everyone else who provided input and contributions to this project!

## License

[GNU General Public License 3](LICENSE), the same as the original. If you distribute a modified version, you must also provide its source code under this license and keep the credits.

## Disclaimer

For educational use only. Do not use it to gain an advantage against other people in online games. Only modify apps that you are allowed to. This project is free: do not buy it from anyone.
