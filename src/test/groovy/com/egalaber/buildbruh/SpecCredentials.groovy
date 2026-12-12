package com.egalaber.buildbruh

/**
 * The secrets of the two tokens every spec starts from: the Teams test-team (first, so its id is
 * {@link BaseBuildBruhSpec#TEST_TEAM_ID}) and other-team are declared by {@link SpecState}, each with a token the
 * REST specs send. The secrets are constants here, as static fields in traits are fragile.
 */
class SpecCredentials {

    /** The secret of the token of the Team test-team, which the REST specs send by default. */
    public static final String TEST_TOKEN_SECRET = 'bruh_testtokenforspecsonly0000000000000000000'

    /** The secret of the token of the Team other-team. */
    public static final String OTHER_TEAM_TOKEN_SECRET = 'bruh_otherteamtokenforspecsonly00000000000000'
}
