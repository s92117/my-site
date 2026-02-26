package com.mysite.core.services.impl;

import com.day.cq.wcm.api.Page;
import com.day.cq.wcm.api.PageManager;
import com.mysite.core.services.ChatbotService;
import org.apache.sling.api.resource.LoginException;
import org.apache.sling.api.resource.ResourceResolver;
import org.apache.sling.api.resource.ResourceResolverFactory;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Component(service = ChatbotService.class, immediate = true)
public class ChatbotServiceImpl implements ChatbotService {

    private static final Logger log = LoggerFactory.getLogger(ChatbotServiceImpl.class);

    // 🔑 Your Gemini API Key
    private static final String API_KEY = "AIzaSyBBwaXAMsiUJGMHlvgh9qaxycXuC8y7HGE";

    private static final String ENDPOINT =
            "https://generativelanguage.googleapis.com/v1/models/gemini-2.5-flash:generateContent?key=";

    // 🔥 Change root if needed
    private static final String ROOT_PATH = "/content/mysite/us/en";

    @Reference
    private ResourceResolverFactory resolverFactory;

    @Override
    public String getAIResponse(String userMessage) {

        if (userMessage == null || userMessage.trim().isEmpty()) {
            return "Please enter a valid message.";
        }

        try (ResourceResolver resolver = getServiceResolver()) {

            // 👋 Handle greetings without AI
            String lower = userMessage.toLowerCase();
            if (lower.equals("hi") || lower.equals("hello") || lower.equals("hey")) {
                return "Hi 👋 How can I help you today?";
            }

            PageManager pageManager = resolver.adaptTo(PageManager.class);
            Page rootPage = pageManager.getPage(ROOT_PATH);

            if (rootPage == null) {
                return "Website root not found.";
            }

            // 🔥 Collect all pages recursively
            List<Page> allPages = new ArrayList<>();
            collectPages(rootPage, allPages);

            // 🔥 Build page context for AI
            StringBuilder pageContext = new StringBuilder();

            for (Page page : allPages) {
                if (page.getTitle() != null) {
                    pageContext.append("Title: ")
                            .append(page.getTitle())
                            .append(", Path: ")
                            .append(page.getPath())
                            .append(". ");
                }
            }

            // 🔥 Improved conversational prompt
            String prompt =
                    "You are a friendly banking website assistant.\n\n" +

                            "If the user question matches one of the pages below, respond ONLY like this:\n" +
                            "You can explore it here: <a href='PAGE_PATH.html'>PAGE_TITLE</a>\n\n" +

                            "If no page matches, reply politely that information was not found.\n\n" +

                            "Available Pages:\n" +
                            pageContext.toString() + "\n\n" +

                            "User Question: " + userMessage;

            String aiResponse = callGemini(prompt);

            if (aiResponse == null ||
                    aiResponse.trim().isEmpty() ||
                    aiResponse.equalsIgnoreCase("No response generated.")) {

                return "Sorry, I couldn't find relevant information.";
            }

            return aiResponse;

        } catch (Exception e) {
            log.error("Chatbot error", e);
            return "Error contacting AI service.";
        }
    }

    // 🔥 Recursive page collector
    private void collectPages(Page page, List<Page> pages) {

        pages.add(page);

        Iterator<Page> children = page.listChildren();
        while (children.hasNext()) {
            collectPages(children.next(), pages);
        }
    }

    // 🔥 Service resolver (Cloud required)
    private ResourceResolver getServiceResolver() throws LoginException {

        Map<String, Object> param = new HashMap<>();
        param.put(ResourceResolverFactory.SUBSERVICE, "chatbot-service");

        return resolverFactory.getServiceResourceResolver(param);
    }

    // 🔥 Gemini API call
    private String callGemini(String prompt) throws Exception {

        String safePrompt = prompt.replace("\"", "\\\"");

        String payload = "{"
                + "\"contents\":[{"
                + "\"parts\":[{\"text\":\"" + safePrompt + "\"}]"
                + "}]"
                + "}";

        URL url = new URL(ENDPOINT + API_KEY);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();

        connection.setRequestMethod("POST");
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(10000);
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setDoOutput(true);

        try (OutputStream os = connection.getOutputStream()) {
            os.write(payload.getBytes(StandardCharsets.UTF_8));
        }

        int responseCode = connection.getResponseCode();

        InputStream inputStream =
                responseCode == 200
                        ? connection.getInputStream()
                        : connection.getErrorStream();

        String response = new BufferedReader(
                new InputStreamReader(inputStream, StandardCharsets.UTF_8))
                .lines()
                .reduce("", String::concat);

        log.info("Gemini Raw Response: {}", response);

        if (responseCode != 200) {
            return "Gemini API Error: " + response;
        }

        // 🔥 Improved text extraction
        if (response.contains("\"text\"")) {

            int textIndex = response.indexOf("\"text\"");
            int startQuote = response.indexOf("\"", textIndex + 7);
            int endQuote = response.indexOf("\"", startQuote + 1);

            if (startQuote != -1 && endQuote != -1) {
                return response.substring(startQuote + 1, endQuote)
                        .replace("\\n", "")
                        .replace("\\\"", "\"");
            }
        }

        return "Sorry, I couldn't generate a response.";
    }
}