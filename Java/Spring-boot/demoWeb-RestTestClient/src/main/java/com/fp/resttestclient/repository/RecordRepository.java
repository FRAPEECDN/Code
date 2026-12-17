package com.fp.resttestclient.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.fp.resttestclient.model.RecordDto;

/**
 * Provides direct JDBC access to the in-memory records table.
 */
@Repository
public class RecordRepository {
    private final JdbcTemplate jdbcTemplate;
    private final JdbcClient jdbcClient;

    public RecordRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.jdbcClient = JdbcClient.create(jdbcTemplate);
    }

    public List<RecordDto> findAll() {
        return jdbcClient.sql("SELECT id, name FROM records ORDER BY id")
                .query(new RecordRowMapper())
                .list();
    }

    public Optional<RecordDto> findById(long id) {
        return jdbcClient.sql("SELECT id, name FROM records WHERE id = :id")
                .param("id", id)
                .query(new RecordRowMapper())
                .optional();
    }

    public RecordDto create(String name) {
        jdbcTemplate.update("INSERT INTO records (name) VALUES (?)", name);
        Long id = jdbcTemplate.queryForObject("SELECT MAX(id) FROM records", Long.class);
        return new RecordDto(id, name);
    }

    public Optional<RecordDto> update(long id, String name) {
        int updated = jdbcTemplate.update("UPDATE records SET name = ? WHERE id = ?", name, id);
        return updated == 0 ? Optional.empty() : Optional.of(new RecordDto(id, name));
    }

    public boolean delete(long id) {
        return jdbcTemplate.update("DELETE FROM records WHERE id = ?", id) > 0;
    }

    private static final class RecordRowMapper implements RowMapper<RecordDto> {
        @Override
        public RecordDto mapRow(ResultSet resultSet, int rowNumber) throws SQLException {
            return new RecordDto(resultSet.getLong("id"), resultSet.getString("name"));
        }
    }
}
