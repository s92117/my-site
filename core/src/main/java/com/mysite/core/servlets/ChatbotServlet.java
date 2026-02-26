package com.mysite.core.servlets;

import com.mysite.core.services.ChatbotService;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.apache.sling.api.servlets.*;
import org.apache.sling.api.*;

import javax.servlet.Servlet;
import java.io.IOException;
import java.util.stream.Collectors;

@Component(
        service = Servlet.class,
        property = {
                "sling.servlet.paths=/bin/mysite/chatbot",
                "sling.servlet.methods=POST"
        }
)
public class ChatbotServlet extends SlingAllMethodsServlet {

    @Reference
    private ChatbotService chatbotService;

    @Override
    protected void doPost(SlingHttpServletRequest request,
                          SlingHttpServletResponse response)
            throws IOException {

        String body = request.getReader()
                .lines()
                .collect(Collectors.joining());

        String userMessage = body
                .replace("{\"message\":\"", "")
                .replace("\"}", "");

        String reply = chatbotService.getAIResponse(userMessage);

        response.setContentType("application/json");
        response.getWriter()
                .write("{\"reply\":\"" + reply.replace("\"", "\\\"") + "\"}");
    }
}