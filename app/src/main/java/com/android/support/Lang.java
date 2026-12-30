package com.android.support;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Texts of the menu itself (not of your features), translated without Android resources,
 * because resource IDs are lost when the menu is copied to another APK.
 * To add a language, create another map and pick it in t().
 */
public final class Lang {
    private static final Map<String, String> PT = new HashMap<>();

    static {
        PT.put("Settings", "Configurações");
        PT.put("Save feature preferences", "Salvar opções dos mods");
        PT.put("Auto size vertically", "Altura automática");
        PT.put("Appearance", "Aparência");
        PT.put("Theme", "Tema");
        PT.put("Cyan,Green,Purple,Red,Gold", "Ciano,Verde,Roxo,Vermelho,Dourado");
        PT.put("Icon opacity", "Opacidade do ícone");
        PT.put("Menu", "Menu");
        PT.put("Reset all features", "Restaurar todos os mods");
        PT.put("Close settings", "Fechar configurações");
        PT.put("Credits", "Créditos");
        PT.put("Original project (LGLTeam)", "Projeto original (LGLTeam)");
        PT.put("ModMenu GG source code", "Código-fonte do ModMenu GG");
        PT.put("HIDE", "OCULTAR");
        PT.put("MINIMIZE", "MINIMIZAR");
        PT.put("Hold to close the menu", "Segure para encerrar o menu");
        PT.put("Icon hidden. Tap where it was to open the menu", "Ícone oculto. Toque onde ele estava para abrir o menu");
        PT.put("Menu closed", "Menu encerrado");
        PT.put("Reset all features to their defaults?", "Voltar todos os mods para o padrão?");
        PT.put("Input number", "Digite um número");
        PT.put("Input text", "Digite um texto");
        PT.put("Max value: ", "Valor máximo: ");
        PT.put("Invalid number", "Número inválido");
        PT.put("OK", "OK");
        PT.put("Cancel", "Cancelar");
        PT.put("Could not open the link", "Não foi possível abrir o link");
        PT.put("Invalid feature: ", "Recurso inválido: ");
        PT.put("Force load menu", "Forçar abertura do menu");
        PT.put("Saved preferences are enabled. Waiting for the game library to load...\n\nIf you force the menu to load, mods may not apply instantly and you may need to activate them again",
                "As opções salvas estão ativadas. Aguardando a biblioteca do jogo carregar...\n\nSe você forçar a abertura, os mods podem não ser aplicados na hora e talvez seja preciso ativá-los de novo");
    }

    private Lang() {
    }

    public static String t(String text) {
        if ("pt".equals(Locale.getDefault().getLanguage())) {
            String translated = PT.get(text);
            if (translated != null) return translated;
        }
        return text;
    }
}
