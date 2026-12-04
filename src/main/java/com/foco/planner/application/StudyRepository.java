package com.foco.planner.application;

import com.foco.planner.domain.StudyGoal;
import com.foco.planner.domain.StudySession;

import java.io.IOException;
import java.util.List;

public interface StudyRepository {
    List<StudyGoal> loadGoals() throws IOException;

    List<StudySession> loadSessions() throws IOException;

    void saveGoals(List<StudyGoal> goals) throws IOException;

    void saveSessions(List<StudySession> sessions) throws IOException;
}
