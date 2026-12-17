-- Lista nós com valores DIFERENTES por locale na mesma propriedade (típico de d:mltext).
-- Somente leitura. PostgreSQL. Rodar em horário calmo ou em réplica.
-- Para limitar a propriedades específicas, descomente o filtro por local_name no final do WHERE.
SELECT n.uuid,
       st.protocol || '://' || st.identifier AS store,
       (SELECT np.string_value
          FROM alf_node_properties np
          JOIN alf_qname nq ON nq.id = np.qname_id AND nq.local_name = 'name'
          JOIN alf_namespace nns ON nns.id = nq.ns_id
                                AND nns.uri = 'http://www.alfresco.org/model/content/1.0'
         WHERE np.node_id = n.id LIMIT 1)                 AS nome,
       ns.uri || '}' || q.local_name                      AS propriedade,
       string_agg(l.locale_str || '=' || p.string_value, ' | ' ORDER BY l.locale_str) AS valores
  FROM alf_node_properties p
  JOIN alf_node      n  ON n.id  = p.node_id
  JOIN alf_store     st ON st.id = n.store_id
  JOIN alf_qname     q  ON q.id  = p.qname_id
  JOIN alf_namespace ns ON ns.id = q.ns_id
  JOIN alf_locale    l  ON l.id  = p.locale_id
 WHERE p.string_value IS NOT NULL
   AND n.type_qname_id IS NOT NULL
   -- AND q.local_name IN ('title', 'description')
 GROUP BY n.id, n.uuid, st.protocol, st.identifier, ns.uri, q.local_name, p.list_index
HAVING COUNT(DISTINCT l.locale_str)   > 1
   AND COUNT(DISTINCT p.string_value) > 1
 ORDER BY propriedade, nome;
