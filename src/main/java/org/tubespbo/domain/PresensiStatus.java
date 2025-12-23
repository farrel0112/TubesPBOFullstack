package org.tubespbo.domain;

/**
 * Enumerasi status presensi sesuai ERD.
 */
public enum PresensiStatus {
    HADIR("Hadir"),
    IZIN("Izin"),
    ALFA("Alfa");

    private final String dbValue;

    PresensiStatus(String dbValue) {
        this.dbValue = dbValue;
    }

    public String getDbValue() {
        return dbValue;
    }
}
