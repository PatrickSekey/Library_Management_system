package repository;

import model.Branch;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class BranchRepository {
    private final Map<String, Branch> branchesById;

    public BranchRepository() {
        this.branchesById = new ConcurrentHashMap<>();
    }

    public void save(Branch branch) {
        branchesById.put(branch.getId(), branch);
    }

    public Optional<Branch> findById(String id) {
        return Optional.ofNullable(branchesById.get(id));
    }

    public List<Branch> findAll() {
        return new ArrayList<>(branchesById.values());
    }

    public void delete(String id) {
        branchesById.remove(id);
    }

    public boolean exists(String id) {
        return branchesById.containsKey(id);
    }
}