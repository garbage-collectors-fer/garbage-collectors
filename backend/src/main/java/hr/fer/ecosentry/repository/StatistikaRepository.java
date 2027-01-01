package hr.fer.ecosentry.repository;

import hr.fer.ecosentry.model.Prijava;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

/**
 * Upiti za statistiku redara, prema db/upiti/statistika.sql. Samo čitaju podatke.
 * Razdoblje je [od, do): početak je uključen, kraj nije.
 * Odbačene prijave (ODBACENO) ne ulaze u statistiku.
 */
public interface StatistikaRepository extends Repository<Prijava, Long> {

    // imena gettera odgovaraju aliasima (AS ...) u upitima
    interface MjesecRedak {
        String getMjesec();
        long getBroj();
        long getRijesene();
    }

    interface KvartRedak {
        String getKvart();
        long getBroj();
        long getNerijesene();
    }

    //mjesec se računa po našem hrvatskom vremenu, jer je baza na Neonu u UTCu
    @Query(nativeQuery = true, value = """
            SELECT to_char(datum_kreiranja AT TIME ZONE 'Europe/Zagreb', 'YYYY-MM') AS mjesec,
                   COUNT(*) AS broj,
                   COUNT(*) FILTER (WHERE status IN ('OCISCENO', 'SLUZBENA_SANACIJA')) AS rijesene
            FROM prijava
            WHERE status <> 'ODBACENO'
              AND datum_kreiranja >= :od
              AND datum_kreiranja < :do
            GROUP BY to_char(datum_kreiranja AT TIME ZONE 'Europe/Zagreb', 'YYYY-MM')
            ORDER BY 1
            """)
    List<MjesecRedak> poMjesecima(@Param("od") Instant od, @Param("do") Instant kraj);

    //najkritičniji kvartovi = najviše neriješenih prijava
    @Query(nativeQuery = true, value = """
            SELECT COALESCE(kvart, 'Nepoznato') AS kvart,
                   COUNT(*) AS broj,
                   COUNT(*) FILTER (WHERE status IN ('PRIJAVLJENO', 'AKCIJA_U_TIJEKU')) AS nerijesene
            FROM prijava
            WHERE status <> 'ODBACENO'
              AND datum_kreiranja >= :od
              AND datum_kreiranja < :do
            GROUP BY COALESCE(kvart, 'Nepoznato')
            ORDER BY 3 DESC, 2 DESC, 1
            LIMIT 10
            """)
    List<KvartRedak> poKvartovima(@Param("od") Instant od, @Param("do") Instant kraj);
}
