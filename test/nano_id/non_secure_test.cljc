(ns nano-id.non-secure-test
  (:require
   [clojure.string :as str]
   [clojure.test :refer [deftest is testing]]
   [nano-id.alphabet :refer [url-alphabet]]
   [nano-id.non-secure :as ns-id]))

(deftest test-non-secure-nanoid-default
  (testing "non-secure nanoid default size and alphabet"
    (let [id (ns-id/nano-id)]
      (is (string? id))
      (is (= 21 (count id)))
      (doseq [c id]
        (is (some? (str/index-of url-alphabet (str c))))))))

(deftest test-non-secure-nanoid-custom-size
  (testing "non-secure nanoid custom sizes"
    (is (= 10 (count (ns-id/nano-id 10))))
    (is (= 0 (count (ns-id/nano-id 0))))
    (is (= 100 (count (ns-id/nano-id 100))))))

(deftest test-non-secure-nanoid-uniqueness
  (testing "1000 non-secure generated IDs are all unique"
    (let [ids (repeatedly 1000 ns-id/nano-id)]
      (is (= 1000 (count (set ids)))))))

(deftest test-non-secure-custom-alphabet
  (testing "1-arity uses default size of 21"
    (let [abc "xyz"
          gen (ns-id/custom-alphabet abc)
          id (gen)]
      (is (= 21 (count id)))
      (doseq [c id]
        (is (some? (str/index-of abc (str c)))))))
  (testing "non-secure custom alphabet generation"
    (let [abc "xyz"
          gen (ns-id/custom-alphabet abc 10)]
      (is (fn? gen))
      (let [id (gen)]
        (is (= 10 (count id)))
        (doseq [c id]
          (is (some? (str/index-of abc (str c))))))
      (let [id2 (gen 5)]
        (is (= 5 (count id2)))
        (doseq [c id2]
          (is (some? (str/index-of abc (str c)))))))))
