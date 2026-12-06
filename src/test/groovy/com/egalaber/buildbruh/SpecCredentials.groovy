package com.egalaber.buildbruh

import com.egalaber.buildbruh.dsl.Blocks

/**
 * The credentials-only declaration every spec starts from: the Teams test-team (first, so its id is
 * {@link BaseBuildBruhSpec#TEST_TEAM_ID}) and other-team, each with a token the REST specs send.
 */
class SpecCredentials {

    /** The secret of the token of the Team test-team, which the REST specs send by default. */
    public static final String TEST_TOKEN_SECRET = 'bruh_testtokenforspecsonly0000000000000000000'

    /** The secret of the token of the Team other-team. */
    public static final String OTHER_TEAM_TOKEN_SECRET = 'bruh_otherteamtokenforspecsonly00000000000000'

    /**
     * The two Teams with their tokens; each block adds to the Team it is named after (a block runs with that Team's
     * declaration as its delegate, as if written inside `team('test-team') { … }`).
     */
    static Closure declaration(Closure testTeam = null, Closure otherTeam = null) {
        return {
            team('test-team') {
                token 'specs', secret: TEST_TOKEN_SECRET
                Blocks.apply(delegate, testTeam)
            }
            team('other-team') {
                token 'specs', secret: OTHER_TEAM_TOKEN_SECRET
                Blocks.apply(delegate, otherTeam)
            }
        }
    }
}
