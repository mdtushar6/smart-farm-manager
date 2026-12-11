package com.goatfarm.manager
import org.junit.Test
import org.junit.Assert.assertEquals
class SpeciesTest { @Test fun supportedSpecies(){assertEquals(setOf("GOAT","SHEEP","CATTLE","BUFFALO"),Species.entries.map{it.name}.toSet())} }
