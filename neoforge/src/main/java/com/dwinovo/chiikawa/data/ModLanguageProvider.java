package com.dwinovo.chiikawa.data;


import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

public final class ModLanguageProvider extends LanguageProvider {
    private final String locale;

    public ModLanguageProvider(PackOutput output, String locale) {
        super(output, locale);
        this.locale = locale;
    }

    @Override
    protected void addTranslations() {
        LanguageData.addTranslations(locale, this::add);
    }
}


