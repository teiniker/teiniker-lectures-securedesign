package org.se.lab;

// Data transfer object (JSON): {"id":1,"description":"Design Patterns","price":4295}
public record Article(Long id, String description, long price)
{
}
