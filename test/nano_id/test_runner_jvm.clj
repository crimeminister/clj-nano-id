(ns nano-id.test-runner-jvm
  (:require
   [clojure.test :refer [run-tests]]
   [nano-id.core-test]
   [nano-id.non-secure-test]
   [nano-id.secure-test])
  (:gen-class))

(defn -main [& _]
  (let [result (run-tests 'nano-id.core-test 'nano-id.secure-test 'nano-id.non-secure-test)
        {:keys [fail error]} result]
    (System/exit (+ fail error))))
