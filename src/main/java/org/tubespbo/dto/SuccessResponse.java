/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package org.tubespbo.dto;

/**
 *
 * @author farre
 */
public class SuccessResponse {
    public boolean success = true;
    public String message;

    public SuccessResponse(String message) {
        this.message = message;
    }
}
