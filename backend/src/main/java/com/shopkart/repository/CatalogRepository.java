package com.shopkart.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Statement;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class CatalogRepository {

    private final JdbcTemplate jdbc;

    public CatalogRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> list(
        String sql,
        Object... args
    ) {
        return jdbc.queryForList(sql, args);
    }

    public Map<String, Object> one(
        String sql,
        Object... args
    ) {

        var rows = list(sql, args);

        if (rows.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Record not found"
            );
        }

        return rows.getFirst();
    }

    public long count(String sql, Object... args) {

        Long result = jdbc.queryForObject(
            sql, Long.class, args
        );

        return result == null ? 0 : result;
    }

    public int update(String sql, Object... args) {
        return jdbc.update(sql, args);
    }

    public long insert(String sql, Object... args) {

        GeneratedKeyHolder holder =
            new GeneratedKeyHolder();

        jdbc.update(connection -> {

            var statement = connection.prepareStatement(
                sql,
                Statement.RETURN_GENERATED_KEYS
            );

            for (int i = 0; i < args.length; i++) {
                statement.setObject(i + 1, args[i]);
            }

            return statement;

        }, holder);

        return holder.getKey().longValue();
    }
}