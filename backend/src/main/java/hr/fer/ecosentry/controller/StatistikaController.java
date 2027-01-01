package hr.fer.ecosentry.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import hr.fer.ecosentry.dto.StatistikaDto;
import hr.fer.ecosentry.service.StatistikaService;

@RestController
@RequestMapping("/api/statistika")
public class StatistikaController {

    private final StatistikaService statistikaService;

    public StatistikaController(StatistikaService statistikaService) {
        this.statistikaService = statistikaService;
    }

    //npr. /api/statistika?od=2026-10-01&do=2026-12-31
    @GetMapping
    @PreAuthorize("hasRole('REDAR')")           //statistiku vidi samo redar
    public StatistikaDto dohvati(
            @RequestParam(name = "od", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate odDatuma,
            @RequestParam(name = "do", required = false)        //"do" je rezervirana riječ u Javi
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate doDatuma) {

        return statistikaService.izracunaj(odDatuma, doDatuma);
    }
}
