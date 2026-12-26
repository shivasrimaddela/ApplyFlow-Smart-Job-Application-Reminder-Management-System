package com.applyflow.service;

import com.applyflow.dto.StatsDto;
import com.applyflow.dto.StatsDto.MonthCount;
import com.applyflow.entity.ApplicationStatus;
import com.applyflow.entity.User;
import com.applyflow.repository.JobApplicationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class StatsService {

    private final JobApplicationRepository repository;
    private final UserService userService;

    public StatsService(JobApplicationRepository repository, UserService userService) {
        this.repository = repository;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public StatsDto getStats(String email) {
        User user = userService.getUserEntityByEmail(email);
        Long userId = user.getId();

        long total = repository.countByUserId(userId);

        // Build a map with all statuses defaulting to 0, then fill in real counts
        Map<String, Long> byStatus = Arrays.stream(ApplicationStatus.values())
                .collect(Collectors.toMap(
                        Enum::name, s -> 0L,
                        (a, b) -> a, LinkedHashMap::new));

        repository.countByUserIdGroupByStatus(userId)
                .forEach(row -> byStatus.put(row[0].toString(), (Long) row[1]));

        List<MonthCount> byMonth = repository.countByUserIdGroupByMonth(userId)
                .stream()
                .map(row -> new MonthCount(row[0].toString(), ((Number) row[1]).longValue()))
                .collect(Collectors.toList());

        return new StatsDto(total, byStatus, byMonth);
    }
}
