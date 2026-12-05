package com.example.helpdesk.domain;

public class DownstreamRejected extends RuntimeException {

    public DownstreamRejected(String message) {
        super(message);
    }
}