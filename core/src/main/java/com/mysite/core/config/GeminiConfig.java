package com.mysite.core.config;


import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

@ObjectClassDefinition(name = "Gemini AI Configuration")
public @interface GeminiConfig {

    @AttributeDefinition(name = "Gemini API Key")
    String apiKey();
}