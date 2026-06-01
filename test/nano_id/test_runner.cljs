(ns nano-id.test-runner
  (:require
   [cljs.test :refer [report successful?] :refer-macros [run-tests]]
   [nano-id.core-test]
   [nano-id.non-secure-test]
   [nano-id.secure-test]))

(defmethod report [:cljs.test/default :end-run-tests] [m]
  (when-not (successful? m)
    (throw (js/Error. "ClojureScript tests failed"))))

(defn -main [& _]
  (run-tests 'nano-id.core-test 'nano-id.secure-test 'nano-id.non-secure-test))
