package ru.bmstu.reactive.model;

public record Result(Task task, String message) {
    public static Result ok(Task task) {
        return new Result(task, "OK");
    }

    public static Result unavailable() {
        return new Result(null, "Сервис задач временно недоступен");
    }
}
