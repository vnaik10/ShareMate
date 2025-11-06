package com.example.sharemate.data.dao
import com.example.sharemate.data.entity.MemberEntity
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MemberDao {
    @Query("SELECT * FROM members ORDER BY name ASC")
    fun getAllMembers(): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members WHERE spaceId = :spaceId ORDER BY name ASC")
    fun getMembersBySpace(spaceId: Long): Flow<List<MemberEntity>> // ADDED

    @Query("SELECT * FROM members WHERE id = :memberId")
    suspend fun getMemberById(memberId: Long): MemberEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMember(member: MemberEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMembers(members: List<MemberEntity>): List<Long> // ADDED bulk insert

    @Delete
    suspend fun deleteMember(member: MemberEntity)

    @Query("DELETE FROM members WHERE id = :memberId")
    suspend fun deleteMemberById(memberId: Long)

    @Query("SELECT COUNT(*) FROM members WHERE spaceId = :spaceId")
    suspend fun getMemberCountInSpace(spaceId: Long): Int // ADDED

    @Query("UPDATE members SET name = :newName WHERE id = :memberId")
    suspend fun updateMemberName(memberId: Long, newName: String)
}

