package com.app.chatApp.dto;

public class OtpDto {
    private String mblNo;
    private String otp;
    private String verificationToken;

    public OtpDto() {
    }

    public OtpDto(String mblNo, String otp) {
        this.mblNo = mblNo;
        this.otp = otp;
    }

    public OtpDto(String mblNo, String otp, String verificationToken) {
        this.mblNo = mblNo;
        this.otp = otp;
        this.verificationToken = verificationToken;
    }

    public String getMblNo() {
        return mblNo;
    }

    public void setMblNo(String mblNo) {
        this.mblNo = mblNo;
    }

    public String getOtp() {
        return otp;
    }

    public void setOtp(String otp) {
        this.otp = otp;
    }

    public String getVerificationToken() {
        return verificationToken;
    }

    public void setVerificationToken(String verificationToken) {
        this.verificationToken = verificationToken;
    }

    @Override
    public String toString() {
        return "OtpDto [mblNo=" + mblNo + ", otp=" + otp + ", verificationToken=" + (verificationToken != null ? "[PROTECTED]" : "null") + "]";
    }
}
