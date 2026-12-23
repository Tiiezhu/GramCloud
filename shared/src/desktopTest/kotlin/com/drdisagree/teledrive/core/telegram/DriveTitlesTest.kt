package com.drdisagree.teledrive.core.telegram

import com.drdisagree.teledrive.domain.model.DriveChannel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DriveTitlesTest {

    @Test
    fun `formatTitle creates GramCloud titles and strips both current and legacy prefixes`() {
        assertEquals("GramCloud", DriveTitles.formatTitle(""))
        assertEquals("GramCloud", DriveTitles.formatTitle("   "))
        assertEquals("GramCloud Work", DriveTitles.formatTitle("Work"))
        assertEquals("GramCloud", DriveTitles.formatTitle("GramCloud"))
        assertEquals("GramCloud Work", DriveTitles.formatTitle("GramCloud Work"))
        assertEquals("GramCloud", DriveTitles.formatTitle("TeleDrive"))
        assertEquals("GramCloud Photos", DriveTitles.formatTitle("TeleDrive Photos"))
        assertEquals(
            "GramCloud " + "a".repeat(DriveTitles.MAX_LABEL_LENGTH),
            DriveTitles.formatTitle("a".repeat(DriveTitles.MAX_LABEL_LENGTH + 12))
        )
    }

    @Test
    fun `detection recognizes both current and legacy drive titles and rejects custom ones`() {
        assertTrue(DriveTitles.isPrimaryDriveTitle("GramCloud"))
        assertTrue(DriveTitles.isPrimaryDriveTitle("TeleDrive"))
        assertFalse(DriveTitles.isPrimaryDriveTitle("GramCloud Work"))
        assertFalse(DriveTitles.isPrimaryDriveTitle("TeleDrive Work"))
        assertFalse(DriveTitles.isPrimaryDriveTitle("My Vault"))

        assertTrue(DriveTitles.isDriveTitle("GramCloud"))
        assertTrue(DriveTitles.isDriveTitle("GramCloud Archive"))
        assertTrue(DriveTitles.isDriveTitle("TeleDrive"))
        assertTrue(DriveTitles.isDriveTitle("TeleDrive Archive"))
        assertFalse(DriveTitles.isDriveTitle("My Vault"))
        assertFalse(DriveTitles.isDriveTitle("TeleDriveBackup"))
    }

    @Test
    fun `migratedTitle renames legacy TeleDrive titles and skips current or custom titles`() {
        assertEquals("GramCloud", DriveTitles.migratedTitle("TeleDrive"))
        assertEquals("GramCloud Photos", DriveTitles.migratedTitle("TeleDrive Photos"))
        assertEquals("GramCloud", DriveTitles.migratedTitle("TeleDrive   "))

        assertNull(DriveTitles.migratedTitle("GramCloud"))
        assertNull(DriveTitles.migratedTitle("GramCloud Photos"))
        assertNull(DriveTitles.migratedTitle("My Private Vault"))
        assertNull(DriveTitles.migratedTitle("TeleDriveCustom"))
        assertNull(DriveTitles.migratedTitle("Backup TeleDrive"))
    }

    @Test
    fun `DriveChannel uses GramCloud prefix and strips legacy TeleDrive prefix too`() {
        assertEquals("GramCloud", DriveChannel.DRIVE_PREFIX)
        assertEquals("GramCloud", DriveChannel.displayNameOf("GramCloud"))
        assertEquals("Photos", DriveChannel.displayNameOf("GramCloud Photos"))
        assertEquals("GramCloud", DriveChannel.displayNameOf("TeleDrive"))
        assertEquals("Photos", DriveChannel.displayNameOf("TeleDrive Photos"))
        assertEquals("My Vault", DriveChannel.displayNameOf("My Vault"))
    }
}
