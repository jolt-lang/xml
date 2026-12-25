(ns jolt.xml-test
  (:require [clojure.test :refer [deftest is run-tests]]
            [jolt.xml]
            [clojure.xml :as cx])
  (:import (javax.xml.stream XMLInputFactory XMLStreamConstants)
           (java.io StringReader)))

;; Walk an XMLStreamReader into a simple {:tag :attrs :content} tree — the same
;; shape cognitect.aws.util.xml builds — to exercise the shim end to end.
(defn- parse [s]
  (let [f   (XMLInputFactory/newInstance)
        rdr (.createXMLStreamReader f (StringReader. s))]
    (loop [stack nil content []]
      (if (.hasNext rdr)
        (let [tok (.next rdr)]
          (cond
            (= tok XMLStreamConstants/START_ELEMENT)
            (let [tag   (keyword (.getLocalName rdr))
                  attrs (into {} (for [i (range (.getAttributeCount rdr))]
                                   [(keyword (.getAttributeLocalName rdr i))
                                    (.getAttributeValue rdr i)]))]
              (recur (conj stack content {:tag tag :attrs attrs}) []))
            (= tok XMLStreamConstants/END_ELEMENT)
            (let [[el pcontent & stack] stack]
              (recur stack (conj pcontent (assoc el :content content))))
            (= tok XMLStreamConstants/CHARACTERS)
            (recur stack (if (.isWhiteSpace rdr) content (conj content (.getText rdr))))
            (= tok XMLStreamConstants/END_DOCUMENT)
            (nth content 0)
            :else (recur stack content)))
        (throw (ex-info "unexpected EOF" {}))))))

(deftest parse-nested
  (is (= {:tag :a :attrs {} :content [{:tag :b :attrs {} :content ["hi"]}]}
         (parse "<a><b>hi</b></a>"))))

(deftest parse-attributes
  (is (= {:tag :a :attrs {:x "1" :y "2"} :content []}
         (parse "<a x=\"1\" y=\"2\"></a>"))))

(deftest parse-empty-element
  (is (= {:tag :a :attrs {} :content [{:tag :b :attrs {} :content []}]}
         (parse "<a><b/></a>"))))

(deftest parse-mixed
  (is (= {:tag :r :attrs {} :content [{:tag :x :attrs {} :content ["1"]}
                                      {:tag :y :attrs {} :content ["2"]}]}
         (parse "<r>\n  <x>1</x>\n  <y>2</y>\n</r>"))))


(deftest clojure-xml-parse-string
  (is (= {:tag :a :attrs {:x "1"} :content [{:tag :b :attrs nil :content ["hi"]}]}
         (cx/parse "<a x=\"1\"><b>hi</b></a>"))))

(deftest clojure-xml-strips-whitespace
  (is (= {:tag :r :attrs nil :content [{:tag :x :attrs nil :content ["1"]}
                                       {:tag :y :attrs nil :content ["2"]}]}
         (cx/parse "<r>\n  <x>1</x>\n  <y>2</y>\n</r>"))))

(deftest clojure-xml-parse-input-source
  ;; the source clojure.data.zip's tests use: an InputSource over a StringReader
  (is (= {:tag :a :attrs nil :content ["hi"]}
         (cx/parse (org.xml.sax.InputSource. (java.io.StringReader. "<a>hi</a>"))))))

;; JVM clojure.xml builds :content with conj onto [], so a non-empty content
;; is a vector and an empty element has nil.
(deftest clojure-xml-content-is-a-vector
  (let [el (cx/parse "<a><b>hi</b><c/></a>")]
    (is (vector? (:content el)))
    (is (vector? (:content (first (:content el)))))
    (is (nil? (:content (second (:content el)))))))

;; SAX delivers a text run in pieces (entities, CDATA); clojure.xml joins the
;; pieces before pushing them as one string.
(deftest clojure-xml-joins-adjacent-text
  (is (= ["tx<yu"] (:content (cx/parse "<d>t<![CDATA[x<y]]>u</d>"))))
  (is (= ["a&b" {:tag :c :attrs nil :content nil}]
         (:content (cx/parse "<a>a&amp;b<c/>  </a>")))))

(defn- parse-error [s]
  (try (cx/parse s) nil
       (catch Exception e (ex-message e))))

;; The JVM throws SAXParseException for each of these. jolt used to answer nil
;; or the elements read before the error.
(deftest clojure-xml-throws-on-bad-input
  (is (re-find #"^XML parse error: " (parse-error "{\"a\": 1}")))
  (is (re-find #"^XML parse error" (parse-error "")))
  (is (re-find #"^XML parse error: " (parse-error "not xml at all")))
  (is (re-find #"^XML parse error: " (parse-error "<a><b>")))
  (is (re-find #"Entity 'bogus'" (parse-error "<a>&bogus;</a>"))))

(deftest parse-error-carries-libxml2-code-and-line
  (let [data (try (cx/parse "<a>\n<b>\n") nil
                  (catch Exception e (ex-data e)))]
    (is (integer? (:code data)))
    (is (integer? (:line data)))))

;; libxml2 keeps the last error until reset, so a good document after a bad one
;; must still parse.
(deftest good-parse-after-bad-parse
  (parse-error "<a><b>")
  (is (= {:tag :a :attrs nil :content ["ok"]} (cx/parse "<a>ok</a>"))))

(deftest stream-reader-next-throws-on-bad-input
  (let [rdr (.createXMLStreamReader (XMLInputFactory/newInstance) (StringReader. "<a><b>"))]
    (is (thrown? Exception (dotimes [_ 10] (.next rdr))))
    (is (false? (.hasNext rdr)))))

(defn -main [& _]
  (let [{:keys [fail error]} (run-tests 'jolt.xml-test)]
    (when (pos? (+ fail error)) (System/exit 1))))
