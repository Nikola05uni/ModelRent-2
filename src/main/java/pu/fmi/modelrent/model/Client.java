package pu.fmi.modelrent.model;

import pu.fmi.modelrent.model.enums.Role;

public class Client {

  private final String name;
  private final Role role;
  private long usedTokensThisMonth;

  public Client(String name, Role role) {
    this.name = name;
    this.role = role;
    this.usedTokensThisMonth = 0;
  }

  public String getName() {
    return name;
  }

  public Role getRole() {
    return role;
  }

  public long getUsedTokensThisMonth() {
    return usedTokensThisMonth;
  }

  public void addUsedTokens(long tokens) {
    this.usedTokensThisMonth += tokens;
  }
}
