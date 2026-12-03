package com.saigonhealthcare.paraclinical.dto;

import jakarta.validation.constraints.Size;

/**
 * Form DTO for entering, saving draft, completing, or correcting a paraclinical order result.
 */
public class ParaclinicalResultForm {

    @Size(max = 4000)
    private String resultText;

    @Size(max = 2000)
    private String technicianNote;

    @Size(max = 500)
    private String correctionReason;

    public ParaclinicalResultForm() {
    }

    public ParaclinicalResultForm(String resultText, String technicianNote, String correctionReason) {
        this.resultText = resultText;
        this.technicianNote = technicianNote;
        this.correctionReason = correctionReason;
    }

    public String getResultText() {
        return resultText;
    }

    public void setResultText(String resultText) {
        this.resultText = resultText;
    }

    public String getTechnicianNote() {
        return technicianNote;
    }

    public void setTechnicianNote(String technicianNote) {
        this.technicianNote = technicianNote;
    }

    public String getCorrectionReason() {
        return correctionReason;
    }

    public void setCorrectionReason(String correctionReason) {
        this.correctionReason = correctionReason;
    }
}
