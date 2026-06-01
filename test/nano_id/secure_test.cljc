(ns nano-id.secure-test
  (:require
   [clojure.string :as str]
   [clojure.test :refer [deftest is testing]]
   [nano-id.alphabet :refer [url-alphabet]]
   [nano-id.secure :refer [custom-alphabet custom-random nano-id random]]))

(deftest test-nanoid-default
  (testing "default size and alphabet"
    (let [id (nano-id)]
      (is (string? id))
      (is (= 21 (count id)))
      (doseq [c id]
        (is (some? (str/index-of url-alphabet (str c))))))))

(deftest test-nanoid-custom-size
  (testing "custom sizes"
    (is (= 10 (count (nano-id 10))))
    (is (= 0 (count (nano-id 0))))
    (is (= 100 (count (nano-id 100))))
    (is (= 1024 (count (nano-id 1024))))))

(deftest test-nanoid-invalid-size
  (testing "invalid sizes throw exception"
    #?(:jank
       (do
         (is (thrown? (nano-id -1)))
         (is (thrown? (nano-id 1025))))
       :default
       (do
         (is (thrown? #?(:clj IllegalArgumentException :cljs js/Error) (nano-id -1)))
         (is (thrown? #?(:clj IllegalArgumentException :cljs js/Error) (nano-id 1025)))))))

(deftest test-nanoid-uniqueness
  (testing "1000 generated IDs are all unique"
    (let [ids (repeatedly 1000 nano-id)]
      (is (= 1000 (count (set ids)))))))

(deftest test-random
  (testing "valid byte counts"
    (is (= 0 (#?(:jank count :default alength) (random 0))))
    (is (= 10 (#?(:jank count :default alength) (random 10))))
    (is (= 1024 (#?(:jank count :default alength) (random 1024)))))
  (testing "invalid byte counts throw exception"
    #?(:jank
       (do
         (is (thrown? (random -1)))
         (is (thrown? (random 1025))))
       :default
       (do
         (is (thrown? #?(:clj IllegalArgumentException :cljs js/RangeError) (random -1)))
         (is (thrown? #?(:clj IllegalArgumentException :cljs js/RangeError) (random 1025)))))))

(deftest test-custom-alphabet
  (testing "1-arity uses default size of 21"
    (let [abc "abc"
          gen (custom-alphabet abc)
          id (gen)]
      (is (= 21 (count id)))
      (doseq [c id]
        (is (some? (str/index-of abc (str c)))))))
  (testing "custom alphabet generation"
    (let [abc "abc"
          gen (custom-alphabet abc 10)]
      (is (fn? gen))
      (let [id (gen)]
        (is (= 10 (count id)))
        (doseq [c id]
          (is (some? (str/index-of abc (str c))))))
      (let [id2 (gen 5)]
        (is (= 5 (count id2)))
        (doseq [c id2]
          (is (some? (str/index-of abc (str c))))))))
  (testing "power-of-2 custom alphabet generation"
    (let [abc "abcd"
          gen (custom-alphabet abc 10)]
      (let [id (gen)]
        (is (= 10 (count id)))
        (doseq [c id]
          (is (some? (str/index-of abc (str c))))))
      (let [id2 (gen 5)]
        (is (= 5 (count id2)))
        (doseq [c id2]
          (is (some? (str/index-of abc (str c)))))))))

(deftest test-custom-random
  (testing "custom random generator is used with correct rejection logic"
    (let [abc "abc"
          mock-bytes #?(:clj (byte-array [0 1 2 255 3 0 1])
                        :cljs (js/Uint8Array. [0 1 2 255 3 0 1])
                        :jank [0 1 2 255 3 0 1])
          mock-random (fn [_] mock-bytes)
          gen (custom-random abc 4 mock-random)]
      (is (= "baac" (gen)))
      (is (= "" (gen 0)))))
  (testing "non-power-of-2 alphabet fetches additional random batches when exhausted"
    (let [abc "abc"
          batches (atom [#?(:clj (byte-array [255 255]) :cljs (js/Uint8Array. [255 255]) :jank [255 255])
                         #?(:clj (byte-array [0 1]) :cljs (js/Uint8Array. [0 1]) :jank [0 1])])
          mock-random (fn [_]
                        (let [bs (first @batches)]
                          (swap! batches rest)
                          bs))
          gen (custom-random abc 2 mock-random)]
      (is (= "ba" (gen)))))
  (testing "power-of-2 alphabet uses bitmask and fetches additional batches when needed"
    (let [abc "abcd"
          batches (atom [#?(:clj (byte-array [0 1]) :cljs (js/Uint8Array. [0 1]) :jank [0 1])
                         #?(:clj (byte-array [2 3]) :cljs (js/Uint8Array. [2 3]) :jank [2 3])])
          mock-random (fn [_]
                        (let [bs (first @batches)]
                          (swap! batches rest)
                          bs))
          gen (custom-random abc 4 mock-random)]
      (is (= "badc" (gen)))
      (is (= "" (gen 0)))))
  (testing "single-character alphabet (power-of-2 with mask 0)"
    (let [mock-bytes #?(:clj (byte-array [10 20 30])
                        :cljs (js/Uint8Array. [10 20 30])
                        :jank [10 20 30])
          gen (custom-random "a" 3 (fn [_] mock-bytes))]
      (is (= "aaa" (gen)))
      (is (= "aa" (gen 2)))))
  (testing "custom size override on custom-random generator"
    (let [mock-bytes #?(:clj (byte-array [0 1 2 255 3 0 1])
                        :cljs (js/Uint8Array. [0 1 2 255 3 0 1])
                        :jank [0 1 2 255 3 0 1])
          gen (custom-random "abc" 4 (fn [_] mock-bytes))]
      (is (= "ba" (gen 2))))))
