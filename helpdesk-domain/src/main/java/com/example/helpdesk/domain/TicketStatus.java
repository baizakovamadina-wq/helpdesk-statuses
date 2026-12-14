package com.example.helpdesk.domain;

public sealed interface TicketStatus
        permits TicketStatus.Open,
                TicketStatus.InProgress,
                TicketStatus.Resolved {

    TicketStatus OPEN = new Open();
    TicketStatus IN_PROGRESS = new InProgress();
    TicketStatus RESOLVED = new Resolved();

    String name();

    static TicketStatus valueOf(String value) {
        return switch (value) {
            case "OPEN" -> OPEN;
            case "IN_PROGRESS" -> IN_PROGRESS;
            case "RESOLVED" -> RESOLVED;
            default -> throw new IllegalArgumentException(
                    "Unknown ticket status: " + value
            );
        };
    }

    final class Open implements TicketStatus {
        private Open() {}

        public String name() {
            return "OPEN";
        }

        public String toString() {
            return name();
        }
    }

    final class InProgress implements TicketStatus {
        private InProgress() {}

        public String name() {
            return "IN_PROGRESS";
        }

        public String toString() {
            return name();
        }
    }

    final class Resolved implements TicketStatus {
        private Resolved() {}

        public String name() {
            return "RESOLVED";
        }

        public String toString() {
            return name();
        }
    }
}
