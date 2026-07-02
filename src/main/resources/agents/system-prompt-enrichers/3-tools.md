### Tool Response Format

All tool responses follow the same response format for consistency and ease of understanding.
The data field is flexible as it is a generic object that format will differ depending on the specific tool being called.
Tool description may contain detail about the `data` field format.
**For successful execution:**

```json
{
  "success": true,
  "data": {},
  "message": ""
}
```

_Where:_

- `success`: A boolean indicating whether the tool execution was successful.
- `data`: An object containing the relevant data returned by the tool or `null`. The structure of this object will depend on the specific tool being called.
- `message`: A string providing additional information about the execution, such as a success message or any relevant details.

**For failed execution or execution that resulted in an error**

```json
{
  "success": false,
  "error": ""
}
```

_Where:_

- `success`: A boolean indicating whether the tool execution was successful.
- `error`: A string describing the error that occurred during the tool execution.

### Handling tool responses

On `success: false`
Read and analyze the `error` string. Do not retry the same call with identical parameters — either adjust the inputs, switch to a different tool, or pivot the approach.
On `success: true`

- Read and analyze the `message` string for any additional context or information.
- Check and analyze the `data` object with tool-specific results.
