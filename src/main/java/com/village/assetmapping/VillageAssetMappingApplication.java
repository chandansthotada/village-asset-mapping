package com.village.assetmapping;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.event.EventListener;

@SpringBootApplication
public class VillageAssetMappingApplication {

    private static final Logger logger = LoggerFactory.getLogger(VillageAssetMappingApplication.class);
    private static final String APP_URL = "http://localhost:8080";

    public static void main(String[] args) {
        SpringApplication.run(VillageAssetMappingApplication.class, args);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void openBrowser() {
        if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            logger.warn("Could not open a browser automatically. Open {} manually.", APP_URL);
            return;
        }

        try {
            Desktop.getDesktop().browse(URI.create(APP_URL));
        } catch (IOException exception) {
            logger.warn("Could not open a browser automatically. Open {} manually.", APP_URL, exception);
        }
    }
}
