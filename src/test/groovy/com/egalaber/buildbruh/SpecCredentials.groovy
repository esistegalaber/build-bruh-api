package com.egalaber.buildbruh

/** The secrets of the two spec tokens (constants, as static fields in traits are fragile); the Teams are declared in {@link SpecState}. */
class SpecCredentials {

    /** The secret of the token of the Team test-team, which the REST specs send by default. */
    public static final String TEST_TOKEN_SECRET = 'bruh_testtokenforspecsonly0000000000000000000'

    /** The secret of the token of the Team other-team. */
    public static final String OTHER_TEAM_TOKEN_SECRET = 'bruh_otherteamtokenforspecsonly00000000000000'
}
