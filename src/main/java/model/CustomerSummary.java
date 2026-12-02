package model;

public record CustomerSummary(int id, String name, String type, String phone,
                              String address, int accountCount) {
}