package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM profiles WHERE email = :email LIMIT 1")
    fun observeProfile(email: String): Flow<ProfileEntity?>

    @Query("SELECT * FROM profiles WHERE email = :email LIMIT 1")
    suspend fun getProfileOnce(email: String): ProfileEntity?

    @Query("SELECT email FROM profiles WHERE email != '' ORDER BY updatedAt DESC")
    fun observeSavedEmails(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: ProfileEntity)

    @Query("DELETE FROM profiles WHERE email = :email")
    suspend fun deleteProfile(email: String)

    @Query("SELECT * FROM tasks WHERE profileEmail = :email ORDER BY week ASC, day ASC, sortOrder ASC, startTime ASC")
    fun observeTasks(email: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE profileEmail = :email")
    suspend fun getTasksOnce(email: String): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTasks(tasks: List<TaskEntity>)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: String)

    @Query("DELETE FROM tasks WHERE profileEmail = :email")
    suspend fun deleteTasksByProfile(email: String)

    @Query("SELECT * FROM task_steps WHERE profileEmail = :email ORDER BY sortOrder ASC")
    fun observeTaskSteps(email: String): Flow<List<TaskStepEntity>>

    @Query("SELECT * FROM task_steps WHERE profileEmail = :email ORDER BY sortOrder ASC")
    suspend fun getTaskStepsOnce(email: String): List<TaskStepEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTaskStep(step: TaskStepEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTaskSteps(steps: List<TaskStepEntity>)

    @Query("DELETE FROM task_steps WHERE id = :stepId")
    suspend fun deleteTaskStepById(stepId: String)

    @Query("DELETE FROM task_steps WHERE taskId = :taskId")
    suspend fun deleteStepsByTaskId(taskId: String)

    @Query("DELETE FROM task_steps WHERE profileEmail = :email")
    suspend fun deleteStepsByProfile(email: String)

    @Query("SELECT * FROM milestones WHERE profileEmail = :email ORDER BY percent ASC")
    fun observeMilestones(email: String): Flow<List<MilestoneEntity>>

    @Query("SELECT * FROM milestones WHERE profileEmail = :email ORDER BY percent ASC")
    suspend fun getMilestonesOnce(email: String): List<MilestoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMilestone(milestone: MilestoneEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMilestones(milestones: List<MilestoneEntity>)

    @Query("DELETE FROM milestones WHERE id = :id")
    suspend fun deleteMilestoneById(id: String)

    @Query("DELETE FROM milestones WHERE profileEmail = :email")
    suspend fun deleteMilestonesByProfile(email: String)

    @Query("SELECT * FROM unlocked_milestones WHERE profileEmail = :email")
    fun observeUnlockedMilestones(email: String): Flow<List<UnlockedMilestoneEntity>>

    @Query("SELECT * FROM unlocked_milestones WHERE profileEmail = :email")
    suspend fun getUnlockedMilestonesOnce(email: String): List<UnlockedMilestoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUnlockedMilestone(entry: UnlockedMilestoneEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUnlockedMilestones(entries: List<UnlockedMilestoneEntity>)

    @Query("DELETE FROM unlocked_milestones WHERE profileEmail = :email AND week = :week")
    suspend fun deleteUnlockedForWeek(email: String, week: Int)

    @Query("DELETE FROM unlocked_milestones WHERE profileEmail = :email")
    suspend fun deleteUnlockedByProfile(email: String)

    @Query("SELECT * FROM custom_rewards WHERE profileEmail = :email")
    fun observeCustomRewards(email: String): Flow<List<CustomRewardEntity>>

    @Query("SELECT * FROM custom_rewards WHERE profileEmail = :email")
    suspend fun getCustomRewardsOnce(email: String): List<CustomRewardEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomReward(reward: CustomRewardEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomRewards(rewards: List<CustomRewardEntity>)

    @Query("DELETE FROM custom_rewards WHERE id = :id")
    suspend fun deleteCustomRewardById(id: String)

    @Query("DELETE FROM custom_rewards WHERE profileEmail = :email")
    suspend fun deleteRewardsByProfile(email: String)

    @Query("SELECT * FROM saved_playlists WHERE profileEmail = :email")
    fun observeSavedPlaylists(email: String): Flow<List<SavedPlaylistEntity>>

    @Query("SELECT * FROM saved_playlists WHERE profileEmail = :email")
    suspend fun getSavedPlaylistsOnce(email: String): List<SavedPlaylistEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedPlaylist(playlist: SavedPlaylistEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedPlaylists(playlists: List<SavedPlaylistEntity>)

    @Query("DELETE FROM saved_playlists WHERE id = :id")
    suspend fun deleteSavedPlaylistById(id: String)

    @Query("DELETE FROM saved_playlists WHERE profileEmail = :email")
    suspend fun deletePlaylistsByProfile(email: String)
}
