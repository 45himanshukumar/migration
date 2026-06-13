package com.poc.migration_poc.config;

import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.extensions.java6.auth.oauth2.AuthorizationCodeInstalledApp;
import com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.store.FileDataStoreFactory;
import com.google.api.services.gmail.Gmail;
import com.google.api.services.gmail.GmailScopes;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Arrays;
import java.util.List;

@Configuration
@Slf4j
public class GmailConfig {
    @Value("${google.credentials-file}")
    private String credentialsFilePath;

    @Value("${google.tokens-directory}")
    private String tokensDirectory;

    @Value("${google.application-name}")
    private String applicationName;


    private static final List<String> SCOPES = Arrays.asList(
            GmailScopes.GMAIL_MODIFY,
            GmailScopes.GMAIL_LABELS
    );

    @Bean
    public Gmail gmailService() throws Exception {
        log.info("Initializing Gmail service with credentials from: {}", credentialsFilePath);

        final NetHttpTransport httpTransport = GoogleNetHttpTransport.newTrustedTransport();
        final GsonFactory jsonFactory = GsonFactory.getDefaultInstance();


        GoogleClientSecrets clientSecrets;
        InputStream credentialsStream = GmailConfig.class.getClassLoader()
                .getResourceAsStream(credentialsFilePath);
        if (credentialsStream == null) {
            throw new java.io.FileNotFoundException(
                    "Credentials file not found on classpath: " + credentialsFilePath);
        }
        try (InputStreamReader reader = new InputStreamReader(credentialsStream)) {
            clientSecrets = GoogleClientSecrets.load(jsonFactory, reader);
        }


        GoogleAuthorizationCodeFlow flow = new GoogleAuthorizationCodeFlow.Builder(
                httpTransport,
                jsonFactory,
                clientSecrets,
                SCOPES)
                .setDataStoreFactory(new FileDataStoreFactory(new File(tokensDirectory)))
                .setAccessType("offline")   // offline = get a refresh token
                .build();


        LocalServerReceiver receiver = new LocalServerReceiver.Builder()
                .setPort(8888)
                .build();

        Credential credential = new AuthorizationCodeInstalledApp(flow, receiver)
                .authorize("user");

        log.info("Gmail service initialized successfully");

        return new Gmail.Builder(httpTransport, jsonFactory, credential)
                .setApplicationName(applicationName)
                .build();
    }
}
