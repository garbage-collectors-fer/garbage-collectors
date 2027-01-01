package hr.fer.ecosentry.dto;

import java.util.List;

/** Odgovor na GET /api/statistika, oblik je dogovoren u docs/api.md. */
public record StatistikaDto(
        List<MjesecDto> poMjesecima,
        long ukupno,
        int postotakRijesenih,
        List<KvartDto> poKvartovima) {

    /** mjesec je u obliku "2026-10" */
    public record MjesecDto(String mjesec, long broj) {
    }

    public record KvartDto(String kvart, long broj, long nerijesene) {
    }
}
