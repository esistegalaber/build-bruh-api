package com.egalaber.buildbruh

import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.context.ImportTestcontainers
import org.springframework.test.context.ContextConfiguration
import org.springframework.test.context.jdbc.Sql
import org.springframework.transaction.annotation.Transactional
import spock.lang.Specification

/**
 * Created by Josip.Mihelko @ Gmail
 */
@ImportTestcontainers(TestDatabase)
@SpringBootTest
@ContextConfiguration
@Transactional
@Sql('/testdata.sql')
abstract class BaseBuildBruhSpec extends Specification {
}
