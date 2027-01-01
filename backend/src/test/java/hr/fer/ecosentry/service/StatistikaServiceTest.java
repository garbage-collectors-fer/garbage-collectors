package hr.fer.ecosentry.service;

import hr.fer.ecosentry.controller.StatistikaController;
import hr.fer.ecosentry.dto.StatistikaDto;
import hr.fer.ecosentry.dto.StatistikaDto.KvartDto;
import hr.fer.ecosentry.dto.StatistikaDto.MjesecDto;
import hr.fer.ecosentry.model.*;
import hr.fer.ecosentry.repository.KategorijaRepository;
import hr.fer.ecosentry.repository.KorisnikRepository;
import hr.fer.ecosentry.repository.PrijavaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Statistika redara: servis i upiti zajedno, na H2 bazi u memoriji (ne dira Neon). */
@DataJpaTest(properties = {"spring.flyway.enabled=false", "spring.jpa.hibernate.ddl-auto=create-drop"})
@Import(StatistikaService.class)
class StatistikaServiceTest {

    @Autowired private StatistikaService service;
    @Autowired private PrijavaRepository prijavaRepository;
    @Autowired private KorisnikRepository korisnikRepository;
    @Autowired private KategorijaRepository kategorijaRepository;

    private Korisnik ana;
    private Kategorija plastika;

    @BeforeEach
    void priprema() {
        ana = korisnikRepository.save(new Korisnik("Ana", "Anić", "ana.statistika@example.com", Uloga.GRADANIN));
        plastika = kategorijaRepository.save(new Kategorija("Test plastika"));
    }

    @Test
    void racunaBrojPoMjesecimaIPostotakBezOdbacenih() {
        prijava("2026-09-10T10:00:00Z", StatusPrijave.OCISCENO, "Trešnjevka");
        prijava("2026-11-05T10:00:00Z", StatusPrijave.SLUZBENA_SANACIJA, "Trešnjevka");
        prijava("2026-11-06T10:00:00Z", StatusPrijave.PRIJAVLJENO, "Maksimir");
        prijava("2026-11-07T10:00:00Z", StatusPrijave.ODBACENO, "Maksimir");

        StatistikaDto s = service.izracunaj(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 11, 30));

        // listopad nema prijava, ali je na popisu s 0
        assertEquals(List.of(new MjesecDto("2026-09", 1), new MjesecDto("2026-10", 0),
                new MjesecDto("2026-11", 2)), s.poMjesecima());
        assertEquals(3, s.ukupno());
        assertEquals(67, s.postotakRijesenih());
        // Maksimir je prvi jer ima neriješenu prijavu, iako Trešnjevka ima više ukupno
        assertEquals(List.of(new KvartDto("Maksimir", 1, 1), new KvartDto("Trešnjevka", 2, 0)), s.poKvartovima());
    }

    @Test
    void graniceRazdobljaSuPoHrvatskomVremenu() {
        prijava("2026-10-31T22:30:00Z", StatusPrijave.PRIJAVLJENO, null);   // 31.10. 23:30 u Zagrebu
        prijava("2026-10-31T23:30:00Z", StatusPrijave.PRIJAVLJENO, null);   // 1.11. 00:30 u Zagrebu

        StatistikaDto listopad = service.izracunaj(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));
        StatistikaDto studeni = service.izracunaj(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));

        assertEquals(List.of(new MjesecDto("2026-10", 1)), listopad.poMjesecima());
        assertEquals(List.of(new MjesecDto("2026-11", 1)), studeni.poMjesecima());
        assertEquals("Nepoznato", studeni.poKvartovima().get(0).kvart());
    }

    @Test
    void bezPrijavaVracaNuleIPraznePopise() {
        assertEquals(new StatistikaDto(List.of(), 0, 0, List.of()), service.izracunaj(null, null));
    }

    @Test
    void pocetakNakonKrajaJeGreska400() {
        var e = assertThrows(ResponseStatusException.class,
                () -> service.izracunaj(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 11, 1)));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatusCode());
    }

    @Test
    void statistikaZahtijevaUloguRedara() throws Exception {
        var metoda = StatistikaController.class.getMethod("dohvati", LocalDate.class, LocalDate.class);
        assertEquals("hasRole('REDAR')", metoda.getAnnotation(PreAuthorize.class).value());
    }

    private void prijava(String datum, StatusPrijave status, String kvart) {
        Prijava p = new Prijava();
        p.setPrijavitelj(ana);
        p.setKategorija(plastika);
        p.setLat(45.8);
        p.setLng(15.9);
        p.setSlikaUrl("https://example.com/test.jpg");
        p.setStatus(status);
        p.setProvjerena(status != StatusPrijave.PRIJAVLJENO);
        p.setKvart(kvart);
        p.setDatum(Instant.parse(datum));
        prijavaRepository.saveAndFlush(p);
    }
}
