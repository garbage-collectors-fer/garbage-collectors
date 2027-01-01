package hr.fer.ecosentry.service;

import hr.fer.ecosentry.dto.StatistikaDto;
import hr.fer.ecosentry.dto.StatistikaDto.KvartDto;
import hr.fer.ecosentry.dto.StatistikaDto.MjesecDto;
import hr.fer.ecosentry.repository.StatistikaRepository;
import hr.fer.ecosentry.repository.StatistikaRepository.MjesecRedak;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class StatistikaService {

    private static final ZoneId ZONA = ZoneId.of("Europe/Zagreb");

    private final StatistikaRepository statistikaRepository;

    public StatistikaService(StatistikaRepository statistikaRepository) {
        this.statistikaRepository = statistikaRepository;
    }

    /** Oba datuma su uključena i oba su neobavezna: bez "od" kreće od prve prijave, bez "do" ide do danas. */
    public StatistikaDto izracunaj(LocalDate odDatuma, LocalDate doDatuma) {
        LocalDate zadnjiDan = doDatuma != null ? doDatuma : LocalDate.now(ZONA);

        if (odDatuma != null && odDatuma.isAfter(zadnjiDan)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Početak razdoblja je nakon kraja.");
        }

        Instant od = odDatuma != null ? odDatuma.atStartOfDay(ZONA).toInstant() : Instant.EPOCH;
        // početak sljedećeg dana, da uđu i prijave predane zadnji dan
        Instant kraj = zadnjiDan.plusDays(1).atStartOfDay(ZONA).toInstant();

        List<MjesecRedak> mjeseci = statistikaRepository.poMjesecima(od, kraj);
        long ukupno = mjeseci.stream().mapToLong(MjesecRedak::getBroj).sum();
        long rijesene = mjeseci.stream().mapToLong(MjesecRedak::getRijesene).sum();
        int postotak = ukupno == 0 ? 0 : (int) Math.round(100.0 * rijesene / ukupno);

        List<KvartDto> kvartovi = statistikaRepository.poKvartovima(od, kraj).stream()
                .map(k -> new KvartDto(k.getKvart(), k.getBroj(), k.getNerijesene()))
                .toList();

        return new StatistikaDto(popuniRupe(mjeseci), ukupno, postotak, kvartovi);
    }

    //GROUP BY ne vraća mjesece bez prijava, a na grafu trebaju biti vidljivi kao 0
    private static List<MjesecDto> popuniRupe(List<MjesecRedak> mjeseci) {
        if (mjeseci.isEmpty()) {
            return List.of();
        }
        Map<String, Long> brojPoMjesecu = mjeseci.stream()
                .collect(Collectors.toMap(MjesecRedak::getMjesec, MjesecRedak::getBroj));

        YearMonth zadnji = YearMonth.parse(mjeseci.getLast().getMjesec());
        List<MjesecDto> rezultat = new ArrayList<>();
        for (YearMonth m = YearMonth.parse(mjeseci.getFirst().getMjesec()); !m.isAfter(zadnji); m = m.plusMonths(1)) {
            rezultat.add(new MjesecDto(m.toString(), brojPoMjesecu.getOrDefault(m.toString(), 0L)));
        }
        return rezultat;
    }
}
