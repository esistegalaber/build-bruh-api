package com.egalaber.buildbruh.dsl

/**
 * What a spec declared and what the last write of it produced. One instance is made in `setupSpec` and handed to every
 * test instance of the spec, because Spock runs `setupSpec` on a shared instance and each test on a new one.
 */
class DeclaredState {

    final StateDeclaration declaration = new StateDeclaration()
    private WrittenState written

    void written(WrittenState written) {
        this.written = written
    }

    /** The ids of the last write; fails when nothing was written yet, as in a lookup made in `setupSpec`. */
    WrittenState written() {
        if (written == null) {
            throw new IllegalStateException('Nothing was written yet: ids can be read in a test, after the base spec has written the declared state')
        }
        written
    }
}
