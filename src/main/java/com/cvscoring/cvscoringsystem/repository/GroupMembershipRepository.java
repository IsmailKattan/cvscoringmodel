package com.cvscoring.cvscoringsystem.repository;

import com.cvscoring.cvscoringsystem.model.GroupMembership;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Repository interface for managing GroupMembership entities.
 * This interface extends JpaRepository, providing CRUD operations and custom query methods for GroupMembership entities.
 */
public interface GroupMembershipRepository extends JpaRepository<GroupMembership, Long> {

    /**
     * Retrieves all group memberships associated with a specific evaluation configuration ID, where the candidate is marked as a winner and not a random filler, ordered by average score in descending order.
     *
     * @param configId the evaluation configuration ID to filter group memberships
     * @return a list of group memberships associated with the specified evaluation configuration ID, where the candidate is marked as a winner and not a random filler, ordered by average score
     */
    List<GroupMembership> findByGroup_Config_IdAndIsWinnerTrueAndIsRandomFillerFalseOrderByAverageScoreDesc(Long configId);

    /**
     * Retrieves all group memberships associated with a specific group ID.
     *
     * @param groupId the group ID to filter group memberships
     * @return a list of group memberships associated with the specified group ID
     */
    List<GroupMembership> findByGroupId(Long groupId);

    /**
     * Checks if a group membership exists for a specific evaluation configuration ID and candidate ID.
     *
     * @param configId    the evaluation configuration ID to check for existence
     * @param candidateId the candidate ID to check for existence
     * @return true if a group membership exists for the given evaluation configuration ID and candidate ID, false otherwise
     */
    boolean existsByGroup_Config_IdAndCandidate_Id(Long configId, Long candidateId);
}