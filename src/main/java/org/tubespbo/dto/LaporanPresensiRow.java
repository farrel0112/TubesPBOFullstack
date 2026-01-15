/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package org.tubespbo.dto;

/**
 *
 * @author farre
 */
public record LaporanPresensiRow(
    int idAbsensi,
    String namaMahasiswa,
    int pertemuanKe,
    String status,
    String namaMk,
    String namaDosen,
    String tanggal
) {}