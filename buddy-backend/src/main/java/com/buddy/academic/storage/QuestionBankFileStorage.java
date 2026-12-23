package com.buddy.academic.storage;

import java.io.IOException;

public interface QuestionBankFileStorage {

    void store(String key, byte[] content, String contentType) throws IOException;

    byte[] read(String key) throws IOException;

    void delete(String key) throws IOException;
}