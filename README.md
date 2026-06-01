# clj-nano-id

A Clojure, ClojureScript, and ClojureNative (`jank`) implementation of **Nano ID**, a tiny, secure, URL-friendly, unique string ID generator.

Unlike standard UUIDs (UUIDv4), Nano ID uses a larger alphabet (`A-Za-z0-9_-`) and has a similar number of unique combinations with a shorter length (21 characters by default).

---

## Installation

Add the following to your `deps.edn` dependencies:

```clojure
clj-nano-id/clj-nano-id {:git/url "https://github.com/crimeminister/clj-nano-id"
                         :git/sha "latest-commit-sha"}
```

---

## Usage

### 1. Secure ID Generation (Default)

By default, `clj-nano-id` uses a cryptographically secure random number generator (`java.security.SecureRandom` on JVM, Web Crypto API or Node.js `crypto` on JS, and C++ `std::random_device` on ClojureNative / `jank`).

```clojure
(require '[nano-id.core :as nano])

;; Generate a secure ID with the default size (21 characters)
(nano/nano-id)
;; => "useandom-26T198340PX7"

;; Generate a secure ID with a custom size
(nano/nano-id 10)
;; => "JACKVERYMI"
```

### 2. Custom Alphabet

You can define a custom generator that uses a specified alphabet.

```clojure
;; Create a generator that only uses lowercase vowels
(let [vowels-id (nano/custom-alphabet "aeiou" 10)]
  (vowels-id))
;; => "aeeiaouoio"

;; Generate a custom-alphabet ID with a different size on the fly
(let [vowels-id (nano/custom-alphabet "aeiou" 10)]
  (vowels-id 5))
;; => "ueeio"
```

### 3. Non-Secure ID Generation

If you do not require cryptographic security and want to prioritize performance, you can use the non-secure generator, which relies on `Math/random` on JVM/JS and `rand-int` on ClojureNative (`jank`).

```clojure
(require '[nano-id.non-secure :as ns])

;; Generate a non-secure ID with the default size (21 characters)
(ns/nano-id)
;; => "lqvwyzrictuseandom-26"

;; Generate a non-secure ID with a custom size
(ns/nano-id 8)
;; => "BUSH_GQZ"

;; Non-secure generator with a custom alphabet
(let [custom-gen (ns/custom-alphabet "0123456789" 6)]
  (custom-gen))
;; => "839401"
```

---

## Development

If you use Nix, run `nix-shell` to enter a development shell with `clojure`, `nodejs`, and `pnpm` (configured via `shell.nix`).

### Running Tests

Run the Clojure JVM test suite:
```bash
clj -M:test:clj
```

Run the ClojureScript test suite (requires Node.js on `PATH`):
```bash
clj -M:test:cljs
```

Run the ClojureNative (`jank`) test suite (requires `jank` on `PATH`):
```bash
clj -M:test:cljn
```

### Linting

```bash
clj -M:lint
```

### Formatting

Formatting uses [Standard Clojure Style](https://github.com/oakmac/standard-clojure-style-js) (configured via `.standard-clj.edn`):

```bash
# Check formatting
pnpx @chrisoakman/standard-clojure-style check

# Fix formatting in-place
pnpx @chrisoakman/standard-clojure-style fix
```

### Building the JAR

To build a JAR of the library:
```bash
clj -T:build clean && clj -T:build jar
```

---

## License

Distributed under the MIT License.
