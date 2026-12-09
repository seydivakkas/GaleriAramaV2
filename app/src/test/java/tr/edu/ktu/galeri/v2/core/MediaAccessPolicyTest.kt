package tr.edu.ktu.galeri.v2.core

import org.junit.Assert.*
import org.junit.Test

class MediaAccessPolicyTest {
    @Test fun legacyDenied() = assertEquals(AccessSnapshot(MediaAccess.NONE, MediaAccess.NONE), MediaAccessPolicy.resolve(26,false,false,false,false))
    @Test fun legacyGranted() = assertEquals(AccessSnapshot(MediaAccess.FULL, MediaAccess.FULL), MediaAccessPolicy.resolve(32,true,false,false,false))
    @Test fun api33Independent() = assertEquals(AccessSnapshot(MediaAccess.FULL, MediaAccess.NONE), MediaAccessPolicy.resolve(33,true,true,false,true))
    @Test fun selectedOnly() = assertEquals(AccessSnapshot(MediaAccess.SELECTED, MediaAccess.SELECTED), MediaAccessPolicy.resolve(34,false,false,false,true))
    @Test fun mixedAccess() = assertEquals(AccessSnapshot(MediaAccess.FULL, MediaAccess.SELECTED), MediaAccessPolicy.resolve(35,false,true,false,true))
    @Test fun revoke() = assertEquals(AccessSnapshot(MediaAccess.NONE, MediaAccess.NONE), MediaAccessPolicy.resolve(35,false,false,false,false))
    @Test fun requestSets() {
        assertEquals(1, MediaAccessPolicy.requestPermissions(32).size)
        assertEquals(2, MediaAccessPolicy.requestPermissions(33).size)
        assertTrue(MediaAccessPolicy.requestPermissions(34).contains("android.permission.READ_MEDIA_VISUAL_USER_SELECTED"))
    }
}
