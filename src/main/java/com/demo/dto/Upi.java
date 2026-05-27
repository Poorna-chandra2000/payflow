package com.demo.dto;



public class Upi {

    private String upiID;

    private Long upiPin;

    private Long oldUpipin;

    public Long getOldUpipin() {
        return oldUpipin;
    }

    public void setOldUpipin(Long oldUpipin) {
        this.oldUpipin = oldUpipin;
    }

    //if user wants to change upi pin then we can use this field to store old upi pin and verify it before changing the upi pin


    public Long getUpiPin() {
        return upiPin;
    }

    public void setUpiPin(Long upiPin) {
        this.upiPin = upiPin;
    }

    private Double openingBalance=0.0;

    Upi(){

    }

    public Upi(String upiID, Long upiPin, Long oldUpipin, Double openingBalance) {
        this.upiID = upiID;
        this.upiPin = upiPin;
        this.oldUpipin = oldUpipin;
        this.openingBalance = openingBalance;
    }


    public String getUpiID() {
        return upiID;
    }


    public void setUpiID(String upiID) {
        this.upiID=upiID;
    }

    public Double getOpeningBalance() {
        return openingBalance;
    }

    public void setOpeningBalance(Double openingBalance) {
        this.openingBalance = openingBalance;
    }
}
