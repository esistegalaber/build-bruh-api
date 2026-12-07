package com.egalaber.buildbruh.auth

import javax.sql.DataSource

/**
 * Makes writes to app_user fail with a real database error while reading still works. Always lift it in a
 * {@code cleanup:} block.
 */
class UnwritableUsers {

    static void on(DataSource dataSource) {
        throw new UnsupportedOperationException('not implemented')
    }

    static void off(DataSource dataSource) {
        throw new UnsupportedOperationException('not implemented')
    }
}
