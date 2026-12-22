package com.tasks.taskservice.controller;

import com.tasks.taskservice.project.ProjectJournal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
public class ProjectJournalController {
    private final ProjectJournal journal;

    public ProjectJournalController(ProjectJournal journal) {
        this.journal = journal;
    }

    @GetMapping("/api/projects/{id}/events")
    public List<ProjectJournal.Entry> events(@PathVariable Long id) {
        return journal.entries(id);
    }
}
