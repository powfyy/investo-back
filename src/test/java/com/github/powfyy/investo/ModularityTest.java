package com.github.powfyy.investo;

import com.tngtech.archunit.core.domain.JavaModifier;
import com.github.powfyy.investo.portfolio.internal.entity.portfolio.PortfolioEntity;
import com.github.powfyy.investo.portfolio.internal.entity.instrument.InstrumentEntity;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ModularityTest {

    @Test
    public void verifyModuleBoundaries() {
        var modules = ApplicationModules.of(InvestoApplication.class);
        modules.verify();
        modules.forEach(module -> {
            var base = module.getBasePackage();
            var api = module.getNamedInterfaces().getByName("api");
            base.stream().filter(type -> type.getModifiers().contains(JavaModifier.PUBLIC))
                .forEach(type -> assertEquals(type.getName().startsWith(base.getName() + ".api."),
                    api.filter(it -> it.contains(type)).isPresent(), type.getName()));
        });
        assertEquals(modules.getModuleByType(PortfolioEntity.class).orElseThrow(),
            modules.getModuleByType(InstrumentEntity.class).orElseThrow());
    }
}
