(ns nano-id.core-test
  (:require
   [clojure.string :as str]
   [clojure.test :refer [deftest is testing]]
   [nano-id.alphabet :refer [url-alphabet]]
   [nano-id.core :as nano]))

(deftest test-core-nano-id
  (testing "default size and alphabet"
    (let [id (nano/nano-id)]
      (is (string? id))
      (is (= 21 (count id)))
      (doseq [c id]
        (is (some? (str/index-of url-alphabet (str c)))))))
  (testing "custom size"
    (let [id (nano/nano-id 10)]
      (is (string? id))
      (is (= 10 (count id)))
      (doseq [c id]
        (is (some? (str/index-of url-alphabet (str c))))))))

(deftest test-core-custom-alphabet
  (testing "1-arity uses default size of 21"
    (let [abc "aeiou"
          gen (nano/custom-alphabet abc)
          id (gen)]
      (is (= 21 (count id)))
      (doseq [c id]
        (is (some? (str/index-of abc (str c)))))))
  (testing "2-arity uses supplied default size and supports override"
    (let [abc "aeiou"
          gen (nano/custom-alphabet abc 10)
          id1 (gen)
          id2 (gen 5)]
      (is (= 10 (count id1)))
      (doseq [c id1]
        (is (some? (str/index-of abc (str c)))))
      (is (= 5 (count id2)))
      (doseq [c id2]
        (is (some? (str/index-of abc (str c))))))))
