{ pkgs ? import <nixpkgs> {} }:

pkgs.mkShell {
  packages = with pkgs; [
    clojure
    nodejs
    pnpm_12
  ];
}
