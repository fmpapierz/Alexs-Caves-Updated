package com.github.alexmodguy.alexscaves.citadel;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Minimal vendored stand-in for Citadel's main class — provides the Log4j LOGGER used by the vendored subset. */
public class Citadel {
    public static final Logger LOGGER = LogManager.getLogger("AlexsCavesCitadel");
}
