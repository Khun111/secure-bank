package com.example.authentication.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.example.authentication.service.AdminConfigurationService;

@Component
public class FeeInitializer {
    
    @Autowired
    private AdminConfigurationService adminConfigService;
    
    @EventListener(ApplicationReadyEvent.class)
    public void initializeFees() {
        adminConfigService.initializeDefaultFees();
    }
}
