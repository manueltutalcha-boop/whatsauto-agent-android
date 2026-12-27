package com.whatsauto.agent.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityVaultTest {

    @Test
    fun decode_recoversAuthorBrandAndOfficialLinksAccurately() {
        assertEquals("Manuel Criollo", SecurityVault.ownerName())
        assertEquals("MC Digital Solutions", SecurityVault.brandName())
        assertEquals("Manuel Criollo — MC Digital Solutions", SecurityVault.creatorFull())
        assertEquals("MC AutoAgent", SecurityVault.appDisplayName())
        assertEquals("com.whatsauto.agent", SecurityVault.expectedPackage())
        assertEquals(
            "2008EE263909711800F7BE0FEE62F1C427E9FEEB633C36FF79131AFF7251781D",
            SecurityVault.expectedCertSha256()
        )
        assertEquals("mcriollo.j23@gmail.com", SecurityVault.contactEmail())
        assertEquals("@mcdigitalsolutions23", SecurityVault.instagramHandle())
        assertEquals(
            "https://www.instagram.com/mcdigitalsolutions23?jplx=NmF3MWgxOXFpb2l2",
            SecurityVault.instagramUrl()
        )
        assertEquals("+57 322 640 6370", SecurityVault.whatsappDisplay())
        assertEquals(
            "https://wa.me/573226406370?text=Hola%20Manuel,%20te%20escribo%20desde%20MC%20AutoAgent",
            SecurityVault.whatsappUrl()
        )
        assertEquals(
            "https://digital-solutions-iota.vercel.app/",
            SecurityVault.websiteUrl()
        )
        assertEquals(
            "© Manuel Criollo • MC Digital Solutions. Todos los derechos reservados.",
            SecurityVault.copyrightNotice()
        )
        assertEquals(
            "© MC Digital Solutions • Manuel Criollo • Original",
            SecurityVault.originalWatermark()
        )
        assertEquals(
            "COPIA NO ORIGINAL • PROPIEDAD DE MANUEL CRIOLLO",
            SecurityVault.clonedWatermark()
        )
        assertTrue(SecurityVault.tamperDialogBody().contains("Manuel Criollo (MC Digital Solutions)"))
    }

    @Test
    fun integrityChecker_detectsClonerAndMultiplePackagePaths() {
        val expectedPkg = SecurityVault.expectedPackage()

        assertFalse(
            IntegrityChecker.isSuspiciousClonerPath(
                "/data/user/0/com.whatsauto.agent/files",
                expectedPkg
            )
        )
        assertTrue(
            IntegrityChecker.isSuspiciousClonerPath(
                "/data/user/0/com.lbe.parallel.intl/parallel/0/com.whatsauto.agent/files",
                expectedPkg
            )
        )
        assertTrue(
            IntegrityChecker.isSuspiciousClonerPath(
                "/data/user/0/com.dual.space.app/virtual/com.whatsauto.agent/files",
                expectedPkg
            )
        )
        assertTrue(
            IntegrityChecker.isSuspiciousClonerPath(
                "/data/user/0/com.fake.clonedpkg/files",
                expectedPkg
            )
        )
    }

    @Test
    fun integrityChecker_normalizesSha256Hashes() {
        assertEquals(
            "AA11BB22",
            IntegrityChecker.normalizeSha256("aa:11:bb:22 ")
        )
    }
}
