package com.sanika.ruleup.model;

public class FlashCard {
    public int imageRes;
    public String text;
    public boolean isCorrect;

    public FlashCard(int imageRes, String text, boolean isCorrect) {
        this.imageRes = imageRes;
        this.text = text;
        this.isCorrect = isCorrect;
    }
}
