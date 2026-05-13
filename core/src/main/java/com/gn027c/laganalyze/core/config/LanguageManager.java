package com.gn027c.laganalyze.core.config;

import com.gn027c.laganalyze.api.ILagAnalyzeConfig;

/**
 * Language Manager — loads language files and provides them to MessageService.
 */
public class LanguageManager {
    private final MessageService messageService;
    private ILagAnalyzeConfig langConfig;

    public LanguageManager(MessageService messageService) {
        this.messageService = messageService;
    }

    public void setLangConfig(ILagAnalyzeConfig langConfig) {
        this.langConfig = langConfig;
        this.messageService.setLangConfig(langConfig);
    }

    public ILagAnalyzeConfig getLangConfig() {
        return langConfig;
    }

    public MessageService getMessageService() {
        return messageService;
    }
}
