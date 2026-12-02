package com.arcaneclash.spell;

import com.arcaneclash.ArcaneClash;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Domain registry values that the match runtime reads every tick. */
class DomainsTest {
    private static final List<String> DOMAIN_IDS = List.of(
            "sukuna_ultimate",
            "mahito_ultimate",
            "gojo_ultimate",
            "megumi_ultimate",
            "dagon_ultimate",
            "hanami_ultimate"
    );

    @BeforeAll
    static void setUp() {
        Domains.init();
    }

    @Test
    void allSixDomainsAreRegistered() {
        for (String id : DOMAIN_IDS) {
            assertTrue(Domains.isDomain(ArcaneClash.id(id)), id + " 未注册");
        }
        assertFalse(Domains.isDomain(ArcaneClash.id("hermione_barrier")));
    }

    @Test
    void domainValuesAreSane() {
        for (String id : DOMAIN_IDS) {
            Domains.Domain domain = Domains.get(ArcaneClash.id(id));
            assertTrue(domain.radius() > 0.0, id + " 半径必须为正");
            assertTrue(domain.power() > 0, id + " 强度必须为正");
            assertTrue(domain.damagePerSecond() > 0.0, id + " 每秒伤害必须为正");
        }
        assertEquals(110, Domains.get(ArcaneClash.id("sukuna_ultimate")).power());
        assertEquals(12.0, Domains.get(ArcaneClash.id("sukuna_ultimate")).radius());
    }
}
