package com.legalvoice;

public class LegalTextProcessor {

    public static String process(String text) {

        if (text == null) return "";

        // Basic cleanup for now
        return text.trim();
    }
}